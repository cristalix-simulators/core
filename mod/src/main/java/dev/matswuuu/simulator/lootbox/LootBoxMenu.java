package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.lootbox.element.*;
import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import dev.matswuuu.simulator.lootbox.option.MultipleOpenOption;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.lootbox.payload.RollLootBoxPayload;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class LootBoxMenu extends AbstractMenu {

    @Getter
    private LootBox lootBox;
    @Getter
    private PlayerLootBoxData playerData;

    @Getter
    private final DonateModal donateModal;
    private final Text balanceText;
    private final VerticalLayout dynamicContent;

    private RollControllerElement controllerElement;
    private SettingsElement settingsElement;
    private OpenButton openButton;
    private RewardPreviewLayout rewardPreviewLayout;

    @Getter
    private SpeedRollOption.RollSpeed selectedSpeed;
    @Getter
    private int selectedCount;

    private boolean unboxing;

    public LootBoxMenu() {
        this.donateModal = new DonateModal();

        this.balanceText = new Text()
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);
        this.dynamicContent = new VerticalLayout()
                .setSpacing(14);

        getRootElement().addChild(dynamicContent);
        addModals(donateModal);
    }

    public void updateLootBox(LootBox lootBox, PlayerLootBoxData playerData) {
        this.lootBox = lootBox;
        this.playerData = playerData;

        this.controllerElement = new RollControllerElement(this);
        this.settingsElement = new SettingsElement(this);
        this.openButton = new OpenButton(this);
        this.rewardPreviewLayout = new RewardPreviewLayout(this);

        settingsElement.setActiveInstant(true);
        openButton.setSizeX(settingsElement.getSizeX());

        dynamicContent.clearChildren();
        dynamicContent.addChild(controllerElement, settingsElement, openButton, rewardPreviewLayout);

        setHeader(lootBox.getSettings().getTitle());
        open();
    }

    @Override
    protected void setHeader(String title) {
        super.setHeader(title);
        header.getBackgroundCarved().addChild(balanceText);
    }

    protected void setUnboxing(boolean unboxing) {
        this.unboxing = unboxing;

        header.getBackButton().setActiveInstant(!unboxing);
        header.getCloseButton().setActiveInstant(!unboxing);
        if (unboxing) {
            boolean single = selectedCount == 1;
            settingsElement.setActiveInstant(false);
            settingsElement.setEnabled(single);
            openButton.setActiveInstant(false);
            openButton.setEnabled(single);
            rewardPreviewLayout.setEnabled(single);
        } else {
            controllerElement.setEnabledRolls(1);
            settingsElement.setActiveInstant(true);
            settingsElement.setEnabled(true);
            openButton.setActiveInstant(true);
            openButton.setEnabled(true);
            rewardPreviewLayout.setEnabled(true);
        }
    }

    private void update() {
        if (openButton == null) return; // If menu is not initialized

        LootBoxSettings settings = lootBox.getSettings();
        String currencyEmoji = settings.getCurrencyEmoji();
        String formattedBalance = playerData.getBalance().getFormatted();
        balanceText.setValue(currencyEmoji + " " + formattedBalance);

        openButton.updateText();
        controllerElement.initPreviewRewards();
    }

    @Override
    public void open() {
        controllerElement.setEnabledRolls(1);
        rewardPreviewLayout.getRewardScroll().manualLoading();
        update();
        super.open();
    }

    @Override
    public void close() {
        if (unboxing) return;
        super.close();
    }

    public void setSelectedSpeed(SpeedRollOption.RollSpeed selectedSpeed) {
        this.selectedSpeed = selectedSpeed;
        update();
    }

    public void setSelectedCount(int amount) {
        this.selectedCount = amount;
        update();
    }

    public void roll(List<LootBoxReward> rewards) {
        boolean single = selectedCount == 1;
        settingsElement.setEnabled(single);
        openButton.setEnabled(single);
        rewardPreviewLayout.setEnabled(single);
        controllerElement.roll(rewards, selectedCount, selectedSpeed);
    }

    public void unbox() {
        setUnboxing(true);
        MessageService.get().sendAndAwait(
                "sim:lb-roll-req",
                new RollLootBoxPayload(lootBox.getId(), selectedCount, selectedSpeed),
                "sim:lb-roll-res",
                RollLootBoxPayload.class
        ).whenComplete((response, throwable) -> {
            if (throwable != null) {
                raiseError("§cПроизошла непредвиденная ошибка");
                LoggerUtils.error("Unexpected error while loading items", throwable);
                return;
            }

            this.playerData = response.getUpdatedData();
            update();
            roll(response.getResult());
        });
    }

    public void stopUnboxing() {
        setUnboxing(false);
        update();
    }

    public void raiseOptionAction(LootBoxOption option) {
        switch (option.getModalType()) {
            case ERROR:
                raiseError(option.getUnavailableText());
                break;
            case DONATE:
                donateModal.load(option.getId());
                donateModal.setOnSuccessPurchase(() -> {
                    settingsElement.applyOption(option);
                    if (option instanceof MultipleOpenOption) {
                        playerData.getAvailableCounts().add(((MultipleOpenOption) option).getCount());
                    } else if (option instanceof SpeedRollOption) {
                        playerData.getAvailableSpeeds().add(((SpeedRollOption) option).getSpeed());
                    }
                });
                donateModal.open();
                break;
        }
    }

    public Function<LootBoxReward, Color> getRarityColorProvider() {
        return reward -> reward.getGameObject() instanceof HasRarity
                ? HasRarityElement.fromRarity(((HasRarity) reward.getGameObject()).getRarity())
                : null;
    }

    public boolean hasSufficientBalance() {
        return !playerData.getBalance().lessThan(lootBox.getPrice(selectedCount, playerData.getDiscount()));
    }

    public CompletableFuture<Collection<? extends LootBoxReward>> loadRewards(int loadedCount) {
        return CompletableFuture.completedFuture(lootBox.getRewards());
    }

}
