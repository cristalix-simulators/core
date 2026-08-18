package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.RotatableWorldObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.visual.display.Display;
import org.bukkit.Location;

public class AwakeningTarget extends WorldVisualObject implements RotatableWorldObject {

    private final AwakeningTargetData data;

    public AwakeningTarget(Location location) {
        this.data = new AwakeningTargetData();
        super(location);
        data.setId(getId());
        setLocationAndRotation(location);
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

    public void setDisplay(Display display) {
        data.setDisplay(display);
    }

    public void setScale(double scale) {
        data.setScale(scale);
    }

}
