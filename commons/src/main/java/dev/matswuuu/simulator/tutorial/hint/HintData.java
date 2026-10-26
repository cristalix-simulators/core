package dev.matswuuu.simulator.tutorial.hint;

import dev.matswuuu.simulator.TypeRegistry;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public abstract class HintData {

    public static final TypeRegistry<HintData> REGISTRY = new TypeRegistry<>(HintData.class, map -> {
        map.put(ElementHintData.TYPE, ElementHintData.class);
        map.put(EntityHintData.TYPE, EntityHintData.class);
        map.put(LocationHintData.TYPE, LocationHintData.class);
    });

    private String type;
    private String handlerId;
    private String text;

}
