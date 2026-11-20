package dev.matswuuu.simulator.chat;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.md_5.bungee.chat.ComponentSerializer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Slf4j
@UtilityClass
public class ChatComponents {

    public static final BaseComponent[] EMPTY = new BaseComponent[0];

    private static final String I18N_PREFIX = "i18n.";

    /**
     * Reads a component array from its textual form.
     *
     * <p>Blank input collapses to {@link #EMPTY}, and null components are dropped. Bungee
     * answers blank input and a json null with a single null element, and {@code ChatService}
     * copies the array it broadcasts, so a null element would break the broadcast.
     */
    public static BaseComponent[] parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return EMPTY;
        }
        BaseComponent[] parsed;
        try {
            parsed = ComponentSerializer.parse(raw);
        } catch (RuntimeException e) {
            log.debug("Failed to parse component array, falling back to legacy text. raw={}", raw, e);
            return TextComponent.fromLegacyText(raw);
        }
        if (isBlank(parsed)) {
            return EMPTY;
        }
        return withoutNulls(parsed);
    }

    /**
     * Reads a single component, degrading to a literal text component when the value is not
     * component json. Used for plain strings, which are common in config and in payloads.
     */
    public static BaseComponent parseSingle(String raw) {
        if (raw == null || raw.isBlank()) {
            return new TextComponent("");
        }
        try {
            BaseComponent parsed = firstOf(ComponentSerializer.parse(raw));
            if (parsed != null) {
                return parsed;
            }
        } catch (RuntimeException e) {
            log.debug("Failed to parse component, falling back to plain text. raw={}", raw, e);
        }
        return new TextComponent(raw);
    }

    /**
     * Reads a single component that has to be valid component json, for example a json
     * object payload. Throws instead of degrading to a literal text component so a malformed
     * payload is reported instead of rendered as raw json.
     *
     * @throws IllegalArgumentException when the value is not a valid component
     */
    public static BaseComponent parseRequired(String raw) {
        BaseComponent parsed;
        try {
            parsed = firstOf(ComponentSerializer.parse(raw));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Not a valid component: " + raw, e);
        }
        if (parsed == null) {
            throw new IllegalArgumentException("Not a valid component: " + raw);
        }
        return parsed;
    }

    /**
     * Unwraps the empty text component that wraps a lone extra.
     *
     * @return the component, or {@code null} when the array is null or empty
     */
    public static BaseComponent firstOf(BaseComponent[] parsed) {
        if (parsed == null || parsed.length == 0) {
            return null;
        }
        BaseComponent first = parsed[0];
        if (parsed.length == 1 && first instanceof TextComponent text
                && "".equals(text.getText())) {
            List<BaseComponent> extra = text.getExtra();
            if (extra != null && extra.size() == 1) {
                return extra.getFirst();
            }
        }
        return first;
    }

    /**
     * Replaces every text component whose text is an i18n key with a translatable component,
     * keeping its formatting, events and extras. Walks extras and hover values recursively, so
     * a key used as a hover text is translated as well.
     */
    public static BaseComponent[] translateI18n(BaseComponent[] components) {
        if (components == null) {
            return null;
        }
        BaseComponent[] result = new BaseComponent[components.length];
        for (int i = 0; i < components.length; i++) {
            result[i] = translateI18n(components[i]);
        }
        return result;
    }

    public static BaseComponent translateI18n(BaseComponent component) {
        if (component == null) {
            return null;
        }

        BaseComponent result = component;
        if (component instanceof TextComponent text && isI18nKey(text.getText())) {
            TranslatableComponent translatable = new TranslatableComponent(text.getText());
            translatable.copyFormatting(text, true);
            translatable.setClickEvent(text.getClickEvent());
            translatable.setHoverEvent(text.getHoverEvent());
            translatable.setInsertion(text.getInsertion());
            translatable.setColorRGB(text.getColorRGB());
            if (text.getExtra() != null) {
                translatable.setExtra(new ArrayList<>(text.getExtra()));
            }
            result = translatable;
        }

        HoverEvent hoverEvent = result.getHoverEvent();
        if (hoverEvent != null && hoverEvent.getValue() != null) {
            result.setHoverEvent(new HoverEvent(hoverEvent.getAction(), translateI18n(hoverEvent.getValue())));
        }

        List<BaseComponent> extra = result.getExtra();
        if (extra != null && !extra.isEmpty()) {
            List<BaseComponent> translated = new ArrayList<>(extra.size());
            for (BaseComponent child : extra) {
                translated.add(translateI18n(child));
            }
            result.setExtra(translated);
        }
        return result;
    }

    private static boolean isI18nKey(String text) {
        return text != null && text.startsWith(I18N_PREFIX);
    }

    private static BaseComponent[] withoutNulls(BaseComponent[] parsed) {
        return Arrays.stream(parsed)
                .filter(Objects::nonNull)
                .toArray(BaseComponent[]::new);
    }

    private static boolean isBlank(BaseComponent[] parsed) {
        return parsed.length == 0
                || (parsed.length == 1 && parsed[0] instanceof TextComponent text
                && "".equals(text.getText())
                && (text.getExtra() == null || text.getExtra().isEmpty()));
    }

}
