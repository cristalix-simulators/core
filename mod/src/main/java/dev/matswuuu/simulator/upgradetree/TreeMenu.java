package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.message.MessageService;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.event.input.MouseWheelEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.input.Keyboard;

public class TreeMenu extends AbstractGuiScreen {

    private final TreeData data;
    private final Container context;
    private final Text counter;
    private final Button resetButton;

    public TreeMenu(TreeData data) {
        this.data = data;
        setAlpha(0);

        context = new Container();
        context.setOrigin(Relative.CENTER);
        context.setScale(new V3(0.8, 0.8, 0.8));
        addChild(context);
        context.addChild(data.getElements());

        registerEvent(MouseWheelEvent.class, event -> {
            double scale = context.getScale().getX();
            scale += event.getDWheel() / 1200d;
            scale = Math.min(Math.max(scale, 0.2), 1.5);
            context.getScale().set(scale);
        });

        double sideBarWidth = 400;

        VerticalLayout sideLayout = new VerticalLayout(14);
        sideLayout.setOriginAndAlign(Relative.BOTTOM_RIGHT)
                .setPos(new V3(-16, -16));
        addChild(sideLayout);

        VerticalLayout descriptionLayout = new VerticalLayout(24);
        descriptionLayout.setInset(new V3(14, 14))
                .setColor(Palette.GREY_MIDDLE.alpha(0.62));
        sideLayout.addChild(descriptionLayout);

        Text description = new Text(data.getDescription());
        description.setAutoSkip(sideBarWidth - 28);
        descriptionLayout.addChild(description);

        counter = new Text();
        counter.setAutoSkip(sideBarWidth - 28);
        descriptionLayout.addChild(counter);
        updateCounter();

        resetButton = new Button("\uE0F1 Сбросить");
        resetButton.setSize(new V3(sideBarWidth, 38))
                .setColor(Palette.BLUE);
        sideLayout.addChild(resetButton);
        resetButton.registerEvent(MouseLeftClickEvent.class, event -> reset());
        updateResetButton();

        Button exitButton = new Button("\uE416 Закрыть");
        exitButton.setSize(new V3(sideBarWidth, 38))
                .setColor(Palette.RED);
        sideLayout.addChild(exitButton);
        exitButton.registerEvent(MouseLeftClickEvent.class, event -> close());
    }

    private void reset() {
        MessageService.get().sendJson(UpgradeTreePayload.RESET_REQUEST_CHANNEL, new UpgradeTreePayload());
    }

    public void updateState(UpgradeTreePayload payload) {
        data.updateState(payload);
        updateCounter();
        updateResetButton();
    }

    private void updateCounter() {
        counter.setValue("Открыто " + data.countUpgraded() + " из " + data.getElementsCount());
    }

    private void updateResetButton() {
        resetButton.setEnabled(data.isResetButtonEnabled());
        resetButton.setActive(data.isResetButtonActive());
    }

    @Override
    public void keyTyped(Screen screen, char c, int code) {
        if (code == Keyboard.KEY_ESCAPE) {
            close();
        } else {
            super.keyTyped(screen, c, code);
        }
    }

}