package dev.matswuuu.simulator.element.confirmation;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.AbstractCarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Setter;

public class ConfirmationElement extends AbstractCarvedRectangle<ConfirmationElement> {

    private final VerticalLayout mainLayout;
    private final Text text;
    private final Button confirmButton;
    private final Button cancelButton;

    @Setter
    private boolean closeOnConfirmClick = true;
    private boolean closeOnCancelClick = true;

    public ConfirmationElement() {
        this.text = new Text();

        this.confirmButton = new Button()
                .setButtonColor(ButtonColor.GREEN);
        this.cancelButton = new Button()
                .setButtonColor(ButtonColor.RED);
        confirmButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            confirmButton.setActive(false);
            fireEvent(new ConfirmEvent(this, true));
            if (closeOnConfirmClick) {
                tryClose();
            }
        });
        cancelButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            cancelButton.setActive(false);
            fireEvent(new ConfirmEvent(this, false));
            if (closeOnCancelClick) {
                tryClose();
            }
        });

        HorizontalLayout buttonsLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(confirmButton, cancelButton);

        this.mainLayout = new VerticalLayout()
                .setInset(10)
                .setSpacing(10)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(text, buttonsLayout);

        setColor(AbstractMenu.BACKGROUND_COLOR);
        addChild(mainLayout);
        setOriginAndAlign(Relative.CENTER);

        setConfirmText("general.yes");
        setCancelText("general.no");
    }

    private void resize() {
        V3 textSize = text.getSize();
        double buttonX = (textSize.getX() - 10) / 2;
        confirmButton.setSizeX(buttonX);
        cancelButton.setSizeX(buttonX);
        setSize(mainLayout.getSize().add(new V3(10, 10)));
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
