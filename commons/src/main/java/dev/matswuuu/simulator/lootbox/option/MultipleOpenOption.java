package dev.matswuuu.simulator.lootbox.option;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class MultipleOpenOption extends LootBoxOption {

    public static final String TYPE = "multiple-open";

    private int count;

}
