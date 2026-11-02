package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public abstract class WorldEntity {

    public static final TypeRegistry<WorldEntity> REGISTRY = new TypeRegistry<>(WorldEntity.class, map -> {
        map.put(NpcWorldEntity.TYPE, NpcWorldEntity.class);
        map.put(LootBoxWorldEntity.TYPE, LootBoxWorldEntity.class);
    });

    private String displayName;
    private Display display;
    private WorldEntityDisplaySettings menuDisplay;
}
