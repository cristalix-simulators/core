package dev.matswuuu.simulator.lootbox.option;

import com.google.gson.annotations.SerializedName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class MultipleOpenOption extends LootBoxOption {

    public static final String TYPE = "multiple-open";

    @SerializedName("count")
    private int count;

}
