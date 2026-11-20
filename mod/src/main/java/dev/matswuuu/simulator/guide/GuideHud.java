package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.element.PlaceholderText;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class GuideHud extends VerticalLayout {

    private static final int X = 350;
    private static final int TEXT_AUTO_SKIP = (X - 28) / 2;
    private static final int MAX_BARS = 32;
    private static final int COUNTER_GAP = 14;

    private final Text headerText;
    private final Text stagesText;
    private final Text descriptionText;
    private final Text footerText;
    private final VerticalLayout contentLayout;

    private int stages;
    private int completedStages;

    public GuideHud() {
        this.headerText = new Text()
                .setFont(Font.MINECRAFT_FIVE)
                .setClientAutoSkip(TEXT_AUTO_SKIP)
                .setScale(1.16)
                .setColor(AbstractMenu.ACCENT_HOVER)
                .setOriginAndAlign(Relative.LEFT);
        this.stagesText = new Text()
                .setColor(AbstractMenu.TEXT_MUTED)
                .setOriginAndAlign(Relative.RIGHT);
        Container header = new Container()
                .setSize(new V3(X - 28, 16))
                .addChild(headerText, stagesText);

        this.descriptionText = new Text()
                .setClientAutoSkip(TEXT_AUTO_SKIP);
        this.footerText = new PlaceholderText()
                .setClientAutoSkip(TEXT_AUTO_SKIP)
                .setColor(AbstractMenu.TEXT_MUTED);

        this.contentLayout = new VerticalLayout()
                .setSpacing(8);

        setInset(14);
        setSpacing(14);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        setPos(new V3(16, 0));
        setOriginAndAlign(Relative.LEFT);
        addChild(header, descriptionText, contentLayout, footerText);
        setSkipRenderWhenDebugInfoOpen(true);

        registerEvent(PreTickEvent.class, event -> {
            boolean hide = !isEnabled() || Enginex.getGameSettings().isChatScreenOpened();
            setAlpha(hide ? 0 : 1);
        });
    }

    public void setHeader(String header) {
        headerText.setValue(header);
        headerText.setEnabled(header != null && !header.isEmpty());
    }

    public void setDescription(String description) {
        descriptionText.setValue(description);
        descriptionText.setEnabled(description != null && !description.isEmpty());
    }

    public void setFooter(String footer) {
        footerText.setValue(footer);
        footerText.setEnabled(footer != null && !footer.isEmpty());
    }

    public void addContent(String text,
                           int required,
                           int completed,
                           int type) {
        if (type == 0) {
            addBarContent(text, required, completed);
        } else {
            addCheckmarkContent(text, required, completed);
        }

        stages++;
        if (completed >= required) completedStages++;
        stagesText.setValue(completedStages + "/" + stages);
        stagesText.setEnabled(contentLayout.getChildCount() > 1);
    }

    private void addBarContent(String text, int required, int completed) {
        int bars = Math.max(1, Math.min(required, MAX_BARS));
        int filled = required <= MAX_BARS
                ? completed
                : (int) Math.round(completed / (double) required * bars);

        Text textElement = new Text(text)
                .setClientAutoSkip(TEXT_AUTO_SKIP)
                .setOriginAndAlign(Relative.LEFT);
        Text countTextElement = new Text("§7" + completed + "/" + required)
                .setClientAutoSkip(TEXT_AUTO_SKIP)
                .setOriginAndAlign(Relative.RIGHT);

        fitLabel(textElement, countTextElement);

        int spacing = 4;
        int barX = ((X - 28) - (bars - 1) * spacing) / bars;
        HorizontalLayout barLayout = new HorizontalLayout()
                .setSpacing(spacing);
        for (int i = 0; i < bars; i++) {
            boolean barCompleted = filled > i;
            Rectangle bar = new Rectangle()
                    .setColor(barCompleted ? AbstractMenu.SUCCESS_HOVER : AbstractMenu.TEXT_PRIMARY)
                    .setSize(new V3(barX, 2));
            barLayout.addChild(bar);
        }

        Container textContainer = new Container()
                .setSize(new V3(X - 28, Math.max(16, textElement.getScaledSizeY())))
                .addChild(textElement, countTextElement);

        VerticalLayout content = new VerticalLayout()
                .setSpacing(4)
                .addChild(textContainer, barLayout);
        contentLayout.addChild(content);
    }

    private void addCheckmarkContent(String text, int required, int completed) {
        boolean done = completed >= required;
        String checkMark = done ? "\uE3F2" : "\uE3FB";

        Text textElement = new Text(text)
                .setLineHeight(18)
                .setOriginAndAlign(Relative.LEFT);
        Text checkMarkText = new Text(checkMark)
                .setColor(done ? AbstractMenu.SUCCESS : AbstractMenu.TEXT_PRIMARY)
                .setOriginAndAlign(Relative.RIGHT);
        fitLabel(textElement, checkMarkText);
        Container content = new Container()
                .setSize(new V3(X - 28, Math.max(16, textElement.getScaledSizeY())))
                .addChild(textElement, checkMarkText);
        contentLayout.addChild(content);
    }

    private static void fitLabel(Text label, Text counter) {
        double reservedWidth = counter.getScaledSizeX() + COUNTER_GAP;
        label.setClientAutoSkip(Math.max(1, (X - 28 - reservedWidth) / (2 * label.getScale().getX())));
    }

    public void clearContent() {
        this.stages = 0;
        this.completedStages = 0;
        contentLayout.clearChildren();
    }

}
