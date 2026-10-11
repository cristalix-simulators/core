package dev.matswuuu.simulator.visual.display.text;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class TextDisplay implements Display {

    public static final String TYPE = "text";

    private String text;
    private String font = "default";

    public boolean isValid() {
        String text = getText();
        return text != null && !text.isEmpty();
    }

    @Override
    public TextDisplay copy() {
        TextDisplay display = new TextDisplay();
        display.setText(getText());
        display.setFont(getFont());
        return display;
    }

}
