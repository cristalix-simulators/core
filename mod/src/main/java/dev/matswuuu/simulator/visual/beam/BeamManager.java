package dev.matswuuu.simulator.visual.beam;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BeamManager implements VisualManager<GuardianBeamData, GuardianBeam> {

    private final Map<UUID, GuardianBeam> beams = new HashMap<>();

    @Override
    public String getType() {
        return GuardianBeamData.TYPE;
    }

    @Override
    public GuardianBeam getVisualObject(UUID id) {
        return beams.get(id);
    }

    @Override
    public void add(GuardianBeamData data) {
        GuardianBeam beam = new GuardianBeam();
        beam.setObjectId(data.getId());
        beam.setStart(MessageUtils.from(data.getStartPos()));
        beam.setEnd(MessageUtils.from(data.getEndPos()));
        beam.setTexture(ResourceLocation.of(data.getTexture()));
        beam.setColor(new Color(data.getColor()));
        beam.setScale(data.getScale());
        beam.setCreatedAt(System.currentTimeMillis());
        beam.setColorOverrides(data.getColorOverrides());

        WorldContext.add(beam);
        beams.put(data.getId(), beam);
    }

    @Override
    public void remove(GuardianBeam beam) {
        WorldContext.remove(beam);
        beams.remove(beam.getObjectId());
    }

    @Override
    public void update(GuardianBeam beam, GuardianBeamData data) {
        beam.setStart(MessageUtils.from(data.getStartPos()));
        beam.setEnd(MessageUtils.from(data.getEndPos()));
        beam.setTexture(ResourceLocation.of(data.getTexture()));
        beam.setColor(new Color(data.getColor()));
        beam.setColorOverrides(data.getColorOverrides());
    }

}
