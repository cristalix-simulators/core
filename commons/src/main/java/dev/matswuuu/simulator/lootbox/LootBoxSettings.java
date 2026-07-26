package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Accessors(chain = true)
@Data
public class LootBoxSettings {

    private boolean enableDropHide;
    private boolean enableBan;

    private String title;
    private String currencyEmoji;
    private List<LootBoxOption> options;

    @SuppressWarnings("unchecked")
    public <T extends LootBoxOption> List<T> getOptions(Class<T> optionType) {
        List<T> options = new ArrayList<>();
        for (LootBoxOption option : this.options) {
            if (optionType.isAssignableFrom(option.getClass())) {
                options.add((T) option);
            }
        }
        return options;
    }

}
