package dev.matswuuu.simulator.visual.beam;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import gg.cristalix.wada.color.Color;
import org.bukkit.Location;

public class GuardianBeam extends WorldVisualObject {

    private final GuardianBeamData data;

    public GuardianBeam(Location location) {
        this.data = new GuardianBeamData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(SimulatorPlayer simulatorPlayer) {
        return data;
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        data.setStartPos(MessageUtils.toArray(location));
    }

    public void setColor(Color color) {
        data.setColor(color.getDecimal());
    }

    public void setTexture(String texture) {
        data.setTexture(texture);
    }

    public void setEndPos(Location location) {
        data.setEndPos(MessageUtils.toArray(location));
    }

    public void setScale(double scale) {
        data.setScale(scale);
    }

}
