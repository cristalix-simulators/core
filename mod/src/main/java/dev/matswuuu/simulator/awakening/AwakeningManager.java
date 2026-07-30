package dev.matswuuu.simulator.awakening;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AwakeningManager implements VisualManager<AwakeningTargetData, AwakeningTarget> {

    private final Map<UUID, AwakeningTarget> targets = new HashMap<>();
    private final AwakeningMenu awakeningMenu = new AwakeningMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                AwakeningMenuPayload.class, "sim:awaken-open",
                payload -> awakeningMenu.open(payload.getCategories())
        );
    }

    @Override
    public String getType() {
        return AwakeningTargetData.TYPE;
    }

    @Override
    public AwakeningTarget getVisualObject(UUID id) {
        return targets.get(id);
    }

    @Override
    public void add(AwakeningTargetData data) {
        AwakeningTarget target = new AwakeningTarget();
        target.setObjectId(data.getId());
        target.apply(data);

        WorldContext.add(target);
        targets.put(data.getId(), target);
    }

    @Override
    public void remove(AwakeningTarget target) {
        WorldContext.remove(target);
        targets.remove(target.getObjectId());
    }

    @Override
    public void update(AwakeningTarget target, AwakeningTargetData data) {
        target.apply(data);
    }

}
