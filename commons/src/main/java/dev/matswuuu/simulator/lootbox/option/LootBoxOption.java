package dev.matswuuu.simulator.lootbox.option;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.TypeRegistry;
import lombok.Data;

@Data
public abstract class LootBoxOption {

    public static final TypeRegistry<LootBoxOption> REGISTRY = new TypeRegistry<>(LootBoxOption.class, (map) -> {
        map.put(MultipleOpenOption.TYPE, MultipleOpenOption.class);
        map.put(SpeedRollOption.TYPE, SpeedRollOption.class);
    });

    @SerializedName("id")
    private String id;
    @SerializedName("modalType")
    private ModalType modalType;
    @SerializedName("unavailableText")
    private String unavailableText;

    public enum ModalType {
        @SerializedName("ERROR")
        ERROR,
        @SerializedName("DONATE")
        DONATE
    }

}
