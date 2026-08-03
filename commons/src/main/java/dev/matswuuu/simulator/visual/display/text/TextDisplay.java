package dev.matswuuu.simulator.visual.display.text;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class TextDisplay implements Display {

    public static final String TYPE = "text";

    private String text;

    @Override
    public TextDisplay copy() {
        TextDisplay display = new TextDisplay();
        display.setText(getText());
        return display;
    }

}
