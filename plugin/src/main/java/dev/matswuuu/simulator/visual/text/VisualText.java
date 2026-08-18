package dev.matswuuu.simulator.visual.text;

import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.RotatableWorldObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

public class VisualText extends WorldVisualObject implements RotatableWorldObject {

    private final WorldTextData data;

    public VisualText(Location location) {
        this.data = new WorldTextData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        return data;
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        data.setPos(MessageUtils.toArray(location));
    }

    @Override
    public void setRotation(double[] rotation) {
        data.setRotation(rotation);
    }

    public void setText(String text) {
        data.setText(text);
    }

    public void setScale(double scale) {
        data.setScale(scale);
    }

}
