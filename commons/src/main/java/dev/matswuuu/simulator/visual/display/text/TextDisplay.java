package dev.matswuuu.simulator.visual.display.text;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class TextDisplay implements Display {

    public static final String TYPE = "text";

    @SerializedName("text")
    private String text;
    @SerializedName("font")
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
