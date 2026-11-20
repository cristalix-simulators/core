package dev.matswuuu.simulator.game.booster;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatBoosterItem extends BoosterItem {

    public static final String TYPE = "stat-booster";

    @SerializedName("stat")
    private Stat stat;

    @Override
    public List<String> getExtraDescription() {
        List<String> descriptions = super.getExtraDescription();
        descriptions.add(stat.getWithName());
        return descriptions;
    }

}
