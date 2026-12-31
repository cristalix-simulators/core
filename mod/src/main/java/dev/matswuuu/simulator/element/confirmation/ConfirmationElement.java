package dev.matswuuu.simulator.element.confirmation;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Setter;

import java.util.function.Consumer;

public class ConfirmationElement extends VerticalLayout {

    private static final int BUTTON_GAP = 8;

    private final Text text;
    private final Button confirmButton;
    private final Button cancelButton;

    @Setter
    private boolean closeOnConfirmClick = true;
    private boolean closeOnCancelClick = true;
    @Setter
    private Consumer<Boolean> onClick = __ -> {};

    public ConfirmationElement() {
        this.text = new Text();

        this.confirmButton = new Button()
                .setButtonColor(AbstractMenu.SUCCESS_BUTTON)
                .setSize(new V3(0, 38));
        this.cancelButton = new Button()
                .setButtonColor(AbstractMenu.DANGER_BUTTON)
                .setSize(new V3(0, 38));
        confirmButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            confirmButton.setActive(false);
            fireEvent(new ConfirmEvent(this, true));
            onClick.accept(true);
            if (closeOnConfirmClick) {
                tryClose();
            }
        });
        cancelButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            cancelButton.setActive(false);
            fireEvent(new ConfirmEvent(this, false));
            onClick.accept(false);
            if (closeOnCancelClick) {
                tryClose();
            }
        });

        HorizontalLayout buttonsLayout = new HorizontalLayout()
                .setSpacing(BUTTON_GAP)
                .addChild(confirmButton, cancelButton);

        setInset(14);
        setSpacing(14);
        setCarveSize(4);
        setColor(AbstractMenu.BACKGROUND_COLOR);
        setOriginAndAlign(Relative.CENTER);
        addChild(text, buttonsLayout);

        setConfirmText("general.yes");
        setCancelText("general.no");
    }

    private void resize() {
        V3 textSize = text.getSize();
        double buttonX = Math.floor((textSize.getX() - BUTTON_GAP) / 4) * 2;
        confirmButton.setSizeX(buttonX);
        cancelButton.setSizeX(buttonX);
    }

    private void tryClose() {
        GuiModal currentModal = Enginex.getCurrentModal();
        if (currentModal != null) {
            currentModal.close();
            return;
        }

        AbstractGuiScreen currentScreen = Enginex.getCurrentScreen();
        if (currentScreen != null) {
            currentScreen.close();
        }
    }

    public ConfirmationElement setMessage(String message) {
        message = TextUtil.getLocalizedText(message);
        text.setValue(TextUtil.wrapMessage(message, 200));
        resize();
        return this;
    }

    public ConfirmationElement setConfirmText(String confirmText) {
        confirmButton.setText(confirmText);
        resize();
        return this;
    }

    public ConfirmationElement setCancelText(String cancelText) {
        cancelButton.setText(cancelText);
        resize();
        return this;
    }

    public void reset() {
        confirmButton.setActiveInstant(true);
        cancelButton.setActiveInstant(true);
    }

}
