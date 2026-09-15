package dev.matswuuu.simulator.event;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.event.payload.EventMenuPayload;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.Flex;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class EventMenu extends AbstractMenu {

    private static final int DESCRIPTION_WRAP_WIDTH = (622 - 28) / 2;
    private static final int DESCRIPTION_LINE_HEIGHT = 16;
    private static final int DESCRIPTION_LINE_SPACING = 8;

    private final VerticalScrollView<VerticalLayout> eventScroll;
    private final CarvedRectangle leftBlock;

    private final Text nameText;
    private final Image previewImage;
    private final Text descriptionText;
    private final CarvedRectangle descriptionLayout;
    private final Flex tagsLayout;
    private final Button button;

    private String eventId;
    private long lastUpdateTime;
    private long timeLeft;

    private Button selectedEventButton;

    public EventMenu() {
        this.eventScroll = new VerticalScrollView<>(VerticalLayout.class)
                .setPos(new V3(14, 14))
                .setSize(new V3(300 - 28 - 14, 0));
        eventScroll.getBar().setColor(Palette.GREY_DARK_62);
        eventScroll.getHandle().setColor(Palette.GREY_62);
        eventScroll.getLayout().setSpacing(8);

        this.leftBlock = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(300, 0))
                .addChild(eventScroll);

        this.nameText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setShadow(true)
                .setScale(1.36)
                .setPos(new V3(14, -14))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        this.tagsLayout = new Flex(LayoutPriority.HORIZONTAL, 300)
                .setSpacing(8)
                .setPos(new V3(14, 14));
        this.previewImage = new Image()
                .setCarveSize(4)
                .setOutline(2)
                .setOutlineColor(Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))
                .setSize(new V3(622, 260))
                .addChild(nameText, tagsLayout);

        this.descriptionText = new Text()
                .setOriginAndAlign(Relative.LEFT)
                .setPos(new V3(14, 0));
        this.descriptionLayout = new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(622, 0))
                .addChild(descriptionText);

        this.button = new Button()
                .setSize(new V3(622, 38));
        button.registerEvent(PreTickEvent.class, event -> {
            if (timeLeft == -1) return;
            button.setText("Событие начнется через " + getTime(timeLeft));
        });
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            button.setActiveInstant(false);
            close();

            EventMenuPayload payload = new EventMenuPayload();
            payload.setEventId(eventId);
            MessageService.get().sendJson(EventMenuPayload.REGISTER_REQUEST, payload);
        });

        VerticalLayout rightBlock = new VerticalLayout()
                .setSpacing(10)
                .addChild(previewImage, descriptionLayout, button);
        rightBlock.registerEvent(LayoutRescaleEvent.class, event -> {
            double sizeY = rightBlock.getSizeY();
            eventScroll.setSizeY(sizeY - 28);
            leftBlock.setSizeY(sizeY);
        });

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftBlock, rightBlock);

        getRootElement()
                .addChild(layout);
        setHeader("Событие");
    }

    private String getTime(long left) {
        long delta = System.currentTimeMillis() - lastUpdateTime;
        long timeLeft = (left - delta) / 1000;
        long hours = timeLeft / 3600;
        long minutes = (timeLeft % 3600) / 60;
        long seconds = timeLeft % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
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
        List<EventMenuPayload.EventInfo> events = payload.getEvents().stream()
                .sorted(Comparator.comparingLong(info -> info.getTimeLeft() == -1 ? Long.MIN_VALUE : info.getTimeLeft()))
                .collect(Collectors.toList());

        eventScroll.clearChildren();
        selectedEventButton = null;
        for (EventMenuPayload.EventInfo info : events) {
            Text eventNameText = new Text(info.getDisplayName())
                    .setFont(Font.MINECRAFT_FIVE)
                    .setPos(new V3(14, 14));
            Text stateText = new Text()
                    .setFont(Font.MINECRAFT_FIVE)
                    .setPos(new V3(14, eventNameText.getPosY() + eventNameText.getSizeY() + 10));
            stateText.registerEvent(PreTickEvent.class, event -> {
                long timeLeft = info.getTimeLeft();
                stateText.setValue(timeLeft == -1 ? "§a\uE403§7 АКТИВЕН" : "§c\uE403§7 через " + getTime(timeLeft));
            });

            Button eventButton = new Button()
                    .setButtonColorInstant(AbstractMenu.SELECTABLE_BUTTON)
                    .setSize(new V3(300 - 28 - 14, 14 + 16 + 10 + 16 + 14))
                    .addChild(eventNameText, stateText);
            eventButton.registerEvent(ButtonLeftActionEvent.class, event -> selectEvent(info, eventButton));
            eventScroll.addChild(eventButton);
        }

        int maxLines = 1;
        for (EventMenuPayload.EventInfo info : events) {
            List<String> lines = TextUtil.wrapMessageIntoLines(info.getDescription(), DESCRIPTION_WRAP_WIDTH);
            maxLines = Math.max(maxLines, lines.size());
        }
        descriptionLayout.setSize(new V3(622, maxLines * DESCRIPTION_LINE_HEIGHT + (maxLines - 1) * DESCRIPTION_LINE_SPACING + 28));
        selectEvent(events.get(0), (Button) eventScroll.getChild(0));
    }

    private void selectEvent(EventMenuPayload.EventInfo info,
                             Button eventButton) {
        if (selectedEventButton != null) {
            selectedEventButton.setActiveInstant(true);
        }
        selectedEventButton = eventButton;
        selectedEventButton.setActiveInstant(false);
        showEvent(info);
    }

    private void showEvent(EventMenuPayload.EventInfo info) {
        nameText.setValue(info.getDisplayName());
        descriptionText.setValue(TextUtil.wrapMessageIntoLines(info.getDescription(), DESCRIPTION_WRAP_WIDTH));
        SimulatorTexture.setTexture(previewImage, info.getPreviewTexture());
        tagsLayout.clearChildren();
        info.getTags().stream()
                .map(this::createTagElement)
                .forEach(tagsLayout::addChild);

        this.eventId = info.getEventId();
        this.lastUpdateTime = System.currentTimeMillis();
        this.timeLeft = info.getTimeLeft();

        switch (info.getState()) {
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
