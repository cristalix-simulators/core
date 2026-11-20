package dev.matswuuu.simulator.tutorial.hint;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.TypeRegistry;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public abstract class HintData {

    public static final TypeRegistry<HintData> REGISTRY = new TypeRegistry<>(HintData.class, map -> {
        map.put(ElementHintData.TYPE, ElementHintData.class);
        map.put(WorldHintData.TYPE, WorldHintData.class);
    });

    @SerializedName("type")
    private String type;
    @SerializedName("handlerId")
    private String handlerId;
    @SerializedName("text")
    private String text;

}
