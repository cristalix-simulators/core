package dev.matswuuu.simulator.lootbox;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.lootbox.option.LootBoxOption;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.*;

@Accessors(chain = true)
@Data
public class LootBoxSettings {

    @SerializedName("enableDropHide")
    private boolean enableDropHide;
    @SerializedName("enableBan")
    private boolean enableBan;

    @SerializedName("title")
    private String title;
    @SerializedName("currencyEmoji")
    private String currencyEmoji;
    @SerializedName("options")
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
