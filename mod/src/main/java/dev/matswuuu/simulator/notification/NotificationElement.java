package dev.matswuuu.simulator.notification;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.ClientApi;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.util.ColorUtil;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.AbstractCarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NotificationElement extends AbstractCarvedRectangle<NotificationElement> {

    private static final String URL_REGEX = "https?://[\\w.-]+(?:\\.\\w+)+(?:/\\S*)?";
    private static final String RESOURCE_LOCATION_REGEX = "[a-z0-9_.-]+:[a-z0-9_./\\-]+";
    private static final Pattern IMAGE_PATTERN = Pattern.compile("%image%(" + URL_REGEX + "|"
            + RESOURCE_LOCATION_REGEX + ")\\s?");
    private static final String INVALID_IMAGE_TEXT = "[Invalid image]";
    private static final double CARVE_SIZE = 2;
    private static final double LAYOUT_SPACING = 5;
    private static final double LAYOUT_INSET = 7;
    private static final double IMAGE_SIZE = 16;
    private static final double IMAGE_Y_OFFSET = 1;
    private static final double LINE_SPACING = 8;
    private static final double PROGRESS_HEIGHT = 2;
    private static final String TOKEN_PREFIX = "\u0001IMAGE_";
    private static final String TOKEN_SUFFIX = "\u0002";

    private final int wrapWidth;
    protected VerticalLayout layout;

    @Getter
    private final Notification notification;
    @Setter
    @Getter
    private long removeTime;
    @Getter
    private final String rawMessage;
    @Getter
    private int repeatCount = 1;

    public NotificationElement(Notification notification) {
        this.notification = notification;
        this.rawMessage = notification.getMessage();

        wrapWidth = notification.getMaxWidth();

        buildLayout(notification.getMessage());

        setCarveSize(CARVE_SIZE);
        setColor(AbstractMenu.SURFACE_DIM);
        setOutlineColor(AbstractMenu.OUTLINE_MUTED);
        setOriginAndAlign(Relative.TOP_RIGHT);

        adjustSize();
        setPos(new V3(size.getX(), 0));
        resetRemoveTime();
    }

    private void buildLayout(String message) {
        if (layout != null) {
            removeChild(layout);
        }

        ClientApi clientApi = Enginex.getClientApi();
        String translatedMessage = clientApi.languageManager().getCurrentLocale()
                .formatMessage(message);

        layout = createLayout(preprocessMessage(translatedMessage));
        addChild(layout);

        if (notification.isEnableProgressLine()) {
            addProgressLine(notification.getDuration());
        }
    }

    public void resetRemoveTime() {
        this.removeTime = (long) (System.currentTimeMillis() + notification.getDuration() * 1000);
    }

    public void incrementRepeatCount() {
        repeatCount++;
    }

    public void rebuildWithMessage(String message) {
        buildLayout(message);
        adjustSize();
    }

    private VerticalLayout createLayout(String message) {
        VerticalLayout verticalLayout = new VerticalLayout(LAYOUT_SPACING)
                .setOriginAndAlign(Relative.TOP_LEFT)
                .setInset(new V3(LAYOUT_INSET, LAYOUT_INSET));

        if (message == null || message.isEmpty()) {
            return verticalLayout;
        }

        for (String line : message.split("\n")) {
            addLine(verticalLayout, line);
        }
        return verticalLayout;
    }

    private void addLine(VerticalLayout verticalLayout, String line) {
        HorizontalLayout horizontalLayout = new HorizontalLayout(LINE_SPACING);
        Matcher matcher = IMAGE_PATTERN.matcher(line);

        int lastMatchEnd = 0;
        while (matcher.find()) {
            addTextRange(horizontalLayout, line, lastMatchEnd, matcher.start(), true);
            appendImage(horizontalLayout, matcher.group(1));
            lastMatchEnd = matcher.end();
        }

        addTextRange(horizontalLayout, line, lastMatchEnd, line.length(), false);
        verticalLayout.addChild(horizontalLayout);
    }

    private void addTextRange(HorizontalLayout horizontalLayout, String line, int from, int to,
                              boolean skipColorOnlyText) {
        if (from >= to) {
            return;
        }

        String text = line.substring(from, to).trim();
        if (text.isEmpty()) {
            return;
        }

        if (skipColorOnlyText && ColorUtil.stripColor(text).isEmpty()) {
            return;
        }

        horizontalLayout.addChild(new Text(text).setShadow(true));
    }

    private void appendImage(HorizontalLayout horizontalLayout, String texture) {
        try {
            horizontalLayout.addChild(createImage(texture));
        } catch (IllegalArgumentException ignored) {
            horizontalLayout.addChild(new Text(INVALID_IMAGE_TEXT));
        }
    }

    private Image createImage(String texture) {
        return new Image(texture)
                .setSize(new V3(IMAGE_SIZE, IMAGE_SIZE))
                .setPos(new V3(0, IMAGE_Y_OFFSET));
    }

    private void addProgressLine(double duration) {
        Rectangle progress = new Rectangle()
                .setOriginAndAlign(Relative.LEFT)
                .setColor(AbstractMenu.ACCENT)
                .setSizeY(PROGRESS_HEIGHT)
                .setSizeX(layout.getChild(0).getSize().getX());

        layout.addChild(progress);
        SimpleAnimation.playSize(progress, new V3(0, PROGRESS_HEIGHT), duration, EasingFunc.LINEAR);
    }

    private String preprocessMessage(String message) {
        Map<String, String> imageTokens = new LinkedHashMap<>();
        return restoreImagePatterns(wrapMessage(replaceImagesWithTokens(message, imageTokens)), imageTokens);
    }

    private String replaceImagesWithTokens(String message, Map<String, String> imageTokens) {
        Matcher matcher = IMAGE_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();
        int tokenCounter = 0;

        while (matcher.find()) {
            String token = createToken(tokenCounter++);
            imageTokens.put(token, matcher.group());
            matcher.appendReplacement(buffer, token);
        }

        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private String wrapMessage(String message) {
        StringBuilder wrappedMessage = new StringBuilder();

        for (String line : message.split("\n")) {
            wrappedMessage
                    .append(String.join("\n", Enginex.getClientApi().fontRenderer()
                            .listFormattedStringToWidth(line, wrapWidth)))
                    .append('\n');
        }

        if (wrappedMessage.length() > 0) {
            wrappedMessage.setLength(wrappedMessage.length() - 1);
        }

        return wrappedMessage.toString();
    }

    private String restoreImagePatterns(String message, Map<String, String> imageTokens) {
        for (Map.Entry<String, String> entry : imageTokens.entrySet()) {
            message = message.replace(entry.getKey(), entry.getValue());
        }
        return message;
    }

    private String createToken(int index) {
        return TOKEN_PREFIX + index + TOKEN_SUFFIX;
    }

    private void adjustSize() {
        size = new V3(layout.getSize().getX(), layout.getSize().getY());
    }
}
