package dev.matswuuu.simulator.element;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.settings.KeyBind;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.util.function.TextFormatter;

import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlaceholderText extends Text {

    private static final Pattern BIND_PATTERN = Pattern.compile("%bind:(.*?)%");

    private static final TextFormatter BIND_FORMATTER = (string) -> {
        Matcher matcher = BIND_PATTERN.matcher(string);
        if (!matcher.find()) {
            return string;
        }

        String key = matcher.group(1);
        String value = KeyBind.getDisplayString(key);
        return value != null
                ? matcher.replaceFirst(Matcher.quoteReplacement(value))
                : string;
    };

    public PlaceholderText() {
        super();
        addFormatter(BIND_FORMATTER);
    }

    public PlaceholderText(String... text) {
        this();
        setValue(text);
    }

    public PlaceholderText(Collection<String> text) {
        this();
        setValue(text);
    }

}
