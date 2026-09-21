package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.util.TimeUtils;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatBoosterItem extends BoosterItem {

    public static final String TYPE = "stat-booster";

    private Stat stat;

    @Override
    public List<String> getExtraDescription() {
        List<String> descriptions = super.getExtraDescription();
        descriptions.add(stat.getWithName());
        return descriptions;
    }

}
