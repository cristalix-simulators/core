package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import dev.matswuuu.simulator.lootbox.option.MultipleOpenOption;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.lootbox.payload.RollLootBoxPayload;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class LootBoxMenu extends AbstractMenu {

    private static final double OPEN_BUTTONS_SPACING = 10;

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
    private KeyOpenButton keyOpenButton;
    /**
     * The ways to open the box side by side.
     */
    private HorizontalLayout openButtons;
    private RewardPreviewLayout rewardPreviewLayout;
    private UIHintElement rewardPreviewTutorial;
    private CarvedRectangle footer;

    @Getter
    private SpeedRollOption.RollSpeed selectedSpeed;
    @Getter
    private int selectedCount;

    @Getter
    private boolean unboxing;
    /**
     * Whether the running opening is paid with keys.
     */
    @Setter
    private boolean withKey;

    public LootBoxMenu() {
        this.donateModal = new DonateModal();

        this.balanceText = new Text()
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);
        this.dynamicContent = new VerticalLayout()
                .setSpacing(14);

        TutorialSequence tutorialSequence = new TutorialSequence("loot-box-menu");
        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);

        getRootElement().addChild(dynamicContent);
        addModals(donateModal);
    }

    public void updateLootBox(LootBox lootBox, PlayerLootBoxData playerData) {
        this.lootBox = lootBox;
        this.playerData = playerData;

        infoSequence.clearHints();

        this.openButton = null;
        this.keyOpenButton = null;

        this.controllerElement = new RollControllerElement(this);
        this.settingsElement = new SettingsElement(this);
        this.openButton = new OpenButton(this);
        this.openButtons = new HorizontalLayout()
                .setSpacing(OPEN_BUTTONS_SPACING)
                .addChild(openButton);
        if (lootBox.getKeyCurrency() == null) {
            openButton.setSizeX(settingsElement.getSizeX());
        } else {
            this.keyOpenButton = new KeyOpenButton(this);
            double width = (settingsElement.getSizeX() - OPEN_BUTTONS_SPACING) / 2;
            openButton.setSizeX(width);
            keyOpenButton.setSizeX(width);
            openButtons.addChild(keyOpenButton);
        }
        this.rewardPreviewLayout = new RewardPreviewLayout(this);

        Text footerText = new Text(SimulatorI18n.of(SimulatorI18n.LOOTBOX_LOCK))
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT);
        this.footer = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(settingsElement.getSizeX(), 36))
                .addChild(footerText);

        this.rewardPreviewTutorial = new UIHintElement("reward", rewardPreviewLayout)
                .setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_PREVIEW_TUTORIAL))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        infoSequence.addHint(0, rewardPreviewTutorial);

        dynamicContent.clearChildren();
        dynamicContent.addChild(controllerElement, settingsElement, openButtons, rewardPreviewTutorial, footer);

        setHeader(lootBox.getSettings().getTitle());
        open();
    }

    @Override
    public void setHeader(String title) {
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
            openButtons.setEnabled(single);
            setButtonsActive(false);
            rewardPreviewTutorial.setEnabled(single);
            footer.setEnabled(single);
        } else {
            controllerElement.setEnabledRolls(1);
            settingsElement.setActiveInstant(true);
            settingsElement.setEnabled(true);
            openButtons.setEnabled(true);
            setButtonsActive(true);
            rewardPreviewTutorial.setEnabled(true);
            footer.setEnabled(true);
        }
    }

    private void setButtonsActive(boolean active) {
        openButton.setActiveInstant(active);
        if (keyOpenButton != null) {
            keyOpenButton.setActiveInstant(active);
        }
    }

    private void update() {
        if (openButton == null) return; // If menu is not initialized

        LootBoxSettings settings = lootBox.getSettings();
        String currencyEmoji = settings.getCurrencyEmoji();
        String formattedBalance = playerData.getBalance().getFormatted();
        String balance = currencyEmoji + " " + formattedBalance;
        for (LootBoxHeaderBalance other : playerData.getHeaderBalances()) {
            balance = other.getEmoji() + " " + other.getValue().getFormatted() + "  " + balance;
        }
        if (playerData.getKeys() != null) {
            balance = playerData.getKeyEmoji() + " " + playerData.getKeys().getFormatted() + "  " + balance;
        }
        balanceText.setValue(balance);

        openButton.updateText();
        if (keyOpenButton != null) {
            keyOpenButton.updateText();
        }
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

    @Override
    public void raiseError(String errorText) {
        super.raiseError(errorText);
        stopUnboxing();
    }

    public void setSelectedSpeed(SpeedRollOption.RollSpeed selectedSpeed) {
        this.selectedSpeed = selectedSpeed;
        update();
    }

    public void setSelectedCount(int amount) {
        this.selectedCount = amount;
        update();
    }

    public void roll(List<? extends LootBoxReward> rewards) {
        boolean single = selectedCount == 1;
        settingsElement.setEnabled(single);
        openButtons.setEnabled(single);
        setButtonsActive(false);
        rewardPreviewTutorial.setEnabled(single);
        controllerElement.roll(rewards, selectedCount, selectedSpeed);
    }

    public void unbox() {
        setUnboxing(true);
        MessageService.get().sendAndAwait(
                "sim:lb-roll-req",
                new RollLootBoxPayload(lootBox.getId(), selectedCount, selectedSpeed, withKey),
                "sim:lb-roll-res",
                RollLootBoxPayload.class
        ).whenComplete((response, throwable) -> {
            if (throwable != null) {
                if (!unboxing) {
                    setUnboxing(false);
                    raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
                    LoggerUtils.error("Unexpected error while loading items", throwable);
                }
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
                    if (option instanceof MultipleOpenOption) {
                        playerData.getAvailableCounts().add(((MultipleOpenOption) option).getCount());
                    } else if (option instanceof SpeedRollOption) {
                        playerData.getAvailableSpeeds().add(((SpeedRollOption) option).getSpeed());
                    }
                    settingsElement.applyOption(option);
                });
                donateModal.open();
                break;
        }
    }

    public Function<LootBoxReward, Color> getRarityColorProvider() {
        return reward -> reward.getDefinition() instanceof HasRarityDefinition
                ? HasRarityElement.fromRarity(((HasRarityDefinition) reward.getDefinition()).getRarity())
                : null;
    }

    public boolean hasSufficientBalance() {
        return !playerData.getBalance().lessThan(lootBox.getPrice(selectedCount, playerData.getDiscount()));
    }

    public boolean hasSufficientKeys() {
        return !playerData.getKeys().lessThan(new BigNumber(selectedCount));
    }

    /**
     * Whether the opening can be repeated with the same payment.
     */
    public boolean canAffordRepeat() {
        return withKey ? hasSufficientKeys() : hasSufficientBalance();
    }

    public CompletableFuture<Collection<? extends LootBoxReward>> loadRewards(int loadedCount) {
        return CompletableFuture.completedFuture(lootBox.getRewards());
    }

}
