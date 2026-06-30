package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.lootbox.element.*;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.type.GuiScreenResize;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;
import java.util.function.Function;

public abstract class LootBoxMenu extends AbstractMenu implements LootBox {

    private final LootBoxSettings settings;
    private final LootBoxData data;

    private final ConfirmationModal confirmationModal;
    private final Text balanceText;
    private final RollControllerElement controllerElement;
    private final SettingsElement settingsElement;
    private final OpenButton openButton;
    private final PreviewLayout previewLayout;

    private RollSpeed selectedSpeed;
    private int selectedAmount;

    private boolean unboxing;

    public LootBoxMenu(LootBoxSettings settings, LootBoxData data) {
        this.settings = settings;
        this.data = data;

        ConfirmationElement confirmationElement = new ConfirmationElement();
        this.confirmationModal = new ConfirmationModal(confirmationElement);
        this.balanceText = new Text()
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);
        this.controllerElement = new RollControllerElement(this);
        this.settingsElement = new SettingsElement(this);
        this.openButton = new OpenButton(this);
        this.previewLayout = new PreviewLayout(this);

        settingsElement.setActiveInstant(true); // Update switchers
//        header.setSizeX(settingsElement.getSizeX());
        openButton.setSizeX(settingsElement.getSizeX());

        getRootElement()
                .addChild(controllerElement, settingsElement, openButton, previewLayout);
        addModal(confirmationModal);
        setOpenAnimation(true);
        setCloseAnimation(true);

        setHeader(settings.getTitle());
    }

    @Override
    protected void setHeader(String title) {
        super.setHeader(title);
        header.getBackgroundCarved().addChild(balanceText);
    }

    protected abstract void sendRoll(int amount);

    protected void setUnboxing(boolean unboxing) {
        this.unboxing = unboxing;

        if (unboxing) {
//            boolean single = selectedAmount == 1;
            boolean single = true;
            settingsElement.setActiveInstant(false);
            settingsElement.setEnabled(single);
            openButton.setActiveInstant(false);
            openButton.setEnabled(single);
            previewLayout.setEnabled(single);
        } else {
            controllerElement.setEnabledRolls(1);
            settingsElement.setActiveInstant(true);
            settingsElement.setEnabled(true);
            openButton.setActiveInstant(true);
            openButton.setEnabled(true);
            previewLayout.setEnabled(true);
        }
    }

    public void roll(List<LootBoxReward> rewards) {
        boolean single = selectedAmount == 1;
        settingsElement.setEnabled(single);
        openButton.setEnabled(single);
        previewLayout.setEnabled(single);
        controllerElement.roll(rewards, selectedAmount, selectedSpeed);
    }

    public void error(String errorMessage) {
        openButton.error(errorMessage).thenRun(() -> setUnboxing(false));
    }

    private void update() {
        if (openButton == null) return; // If menu is not initialized

        String currencyEmoji = settings.getCurrencyEmoji();
        Function<Double, String> priceFormatter = settings.getPriceFormatter();
        String formattedBalance = priceFormatter.apply(data.getBalance());
//        header.getBalanceText().setValue(currencyEmoji + " " + formattedBalance);

        openButton.updateText();
        controllerElement.initPreviewRewards();
    }

    @Override
    public void open() {
        controllerElement.setEnabledRolls(1);
        previewLayout.getRewardScroll().manualLoading();
        update();
        super.open();
    }

    @Override
    public void close() {
        if (unboxing) return;
        super.close();
    }

    @Override
    public LootBoxSettings getSettings() {
        return settings;
    }

    @Override
    public LootBoxData getData() {
        return data;
    }

    @Override
    public RollSpeed getSelectedSpeed() {
        return selectedSpeed;
    }

    @Override
    public void setSelectedSpeed(RollSpeed selectedSpeed) {
        this.selectedSpeed = selectedSpeed;
        update();
    }

    @Override
    public int getSelectedAmount() {
        return selectedAmount;
    }

    @Override
    public void setSelectedAmount(int amount) {
        this.selectedAmount = amount;
        update();
    }

    @Override
    public void unbox() {
        setUnboxing(true);
        sendRoll(selectedAmount);
    }

    @Override
    public void stopUnboxing() {
        setUnboxing(false);
        update();
    }

}
