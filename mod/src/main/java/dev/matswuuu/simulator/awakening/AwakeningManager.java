package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplay;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AwakeningManager implements VisualManager<AwakeningTargetData, WorldDisplay> {

    private final Map<UUID, WorldDisplay> targets = new HashMap<>();
    private final AwakeningMenu awakeningMenu = new AwakeningMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                AwakeningMenuPayload.class, "sim:awaken-open",
                payload -> awakeningMenu.open(
                        payload.getMachineId(),
                        payload.getCategories(),
                        payload.getBalance(),
                        payload.getRezonitPrice(),
                        payload.getCatalyst()
                )
        );
    }

    @Override
    public String getType() {
        return AwakeningTargetData.TYPE;
    }

    @Override
    public WorldDisplay getVisualObject(UUID id) {
        return targets.get(id);
    }

    @Override
    public void add(AwakeningTargetData data) {
        WorldDisplay target = new WorldDisplay();
        target.setObjectId(data.getId());
        update(target, data);

        WorldContext.add(target);
        targets.put(data.getId(), target);
    }

    @Override
    public void remove(WorldDisplay target) {
        WorldContext.remove(target);
        targets.remove(target.getObjectId());
    }

    @Override
    public void update(WorldDisplay target, AwakeningTargetData data) {
        target.apply(data);
    }

}
