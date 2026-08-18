package dev.matswuuu.simulator.visual.tutorial;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.RotatableWorldObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.util.function.Consumer;

public class TutorialButton extends WorldVisualObject implements RotatableWorldObject {

    private final TutorialButtonData data;
    private Consumer<SimulatorPlayer> onClick = _ -> {};

    public TutorialButton(Location location) {
        this.data = new TutorialButtonData();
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

    @SuppressWarnings("unchecked")
    public <T extends SimulatorPlayer> void setOnClick(Consumer<T> onClick) {
        this.onClick = simulatorPlayer -> onClick.accept((T) simulatorPlayer);
    }

    public void click(SimulatorPlayer simulatorPlayer) {
        onClick.accept(simulatorPlayer);
    }

}
