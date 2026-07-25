package dev.matswuuu.simulator.lootbox.option;

import dev.matswuuu.simulator.TypeRegistry;
import lombok.Data;

@Data
public abstract class LootBoxOption {

    public static final TypeRegistry<LootBoxOption> REGISTRY = new TypeRegistry<>(LootBoxOption.class, (map) -> {
        map.put(MultipleOpenOption.TYPE, MultipleOpenOption.class);
        map.put(SpeedRollOption.TYPE, SpeedRollOption.class);
    });

    private String id;
    private ModalType modalType;
    private String unavailableText;

    public enum ModalType {
        ERROR,
        DONATE
    }

}
