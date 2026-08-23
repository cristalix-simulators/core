package dev.matswuuu.simulator.event;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class EventMenu extends AbstractMenu {

    private final Text nameText;
    private final Image previewImage;
    private final Text descriptionText;
    private final Flex tagsLayout;
    private final Button button;

    private String eventId;
    private long lastUpdateTime;
    private long timeLeft;

    public EventMenu() {
        this.nameText = new Text()
                .setScale(1.36)
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        this.tagsLayout = new Flex(LayoutPriority.HORIZONTAL, 300)
                .setSpacing(8)
                .setPos(new V3(14, 14));
        this.previewImage = new Image()
                .setCarveSize(4)
                .setOutlineColor(Palette.getOutlineColor(Palette.GRAY_DARK_62))
                .setSize(new V3(622, 260))
                .addChild(nameText, tagsLayout);

        this.descriptionText = new Text()
                .setClientAutoSkip((622 - 28) / 2D);
        VerticalLayout descriptionLayout = new VerticalLayout()
                .setInset(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(descriptionText);
        descriptionLayout.registerEvent(LayoutRescaleEvent.class, event ->
                descriptionLayout.setSize(new V3(622, descriptionLayout.getSizeY())));

        this.button = new Button()
                .setSize(new V3(622, 38));
        button.registerEvent(PreTickEvent.class, event -> {
            if (timeLeft == -1) return;

            long delta = System.currentTimeMillis() - lastUpdateTime;
            long timeLeft = (this.timeLeft - delta) / 1000;
            long hours = timeLeft / 3600;
            long minutes = (timeLeft % 3600) / 60;
            long seconds = timeLeft % 60;
            button.setText(String.format("Событие начнется через %02d:%02d:%02d", hours, minutes, seconds));
        });
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            button.setActiveInstant(false);
            close();

            EventMenuPayload payload = new EventMenuPayload();
            payload.setEventId(eventId);
            MessageService.get().sendJson(EventMenuPayload.REGISTER_REQUEST, payload);
        });

        getRootElement()
                .addChild(previewImage, descriptionLayout, button);
        setHeader("Событие");
    }

    private VerticalLayout createTagElement(String tag) {
        Text text = new Text(tag);
        return new VerticalLayout()
                .setInset(6)
                .setColor(Palette.RED)
                .setCarveSize(2)
                .addChild(text);

    }

    public void setData(EventMenuPayload payload) {
        nameText.setValue(payload.getDisplayName());
        descriptionText.setValue(payload.getDescription());
        SimulatorTexture.setTexture(previewImage, payload.getPreviewTexture());
        tagsLayout.clearChildren();
        payload.getTags().stream()
                .map(this::createTagElement)
                .forEach(tagsLayout::addChild);

        this.eventId = payload.getEventId();
        this.lastUpdateTime = System.currentTimeMillis();
        this.timeLeft = payload.getTimeLeft();

        switch (payload.getState()) {
            case NEXT:
                button.setButtonColorInstant(ButtonColor.YELLOW);
                button.setActiveInstant(false);
                button.setText("Событие начнется через");
                break;
            case PREPARING:
                button.setButtonColorInstant(ButtonColor.GREEN);
                button.setActiveInstant(true);
                button.setText("Зайти на событие");
                break;
            case STARTED:
                button.setButtonColorInstant(ButtonColor.RED);
                button.setActiveInstant(false);
                button.setText("Событие уже идет");
                break;
        }
    }

}
