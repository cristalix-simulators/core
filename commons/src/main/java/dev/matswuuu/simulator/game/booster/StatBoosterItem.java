package dev.matswuuu.simulator.game.booster;

import dev.matswuuu.simulator.stat.Stat;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatBoosterItem extends BoosterItem {

    public static final String TYPE = BoosterItem.TYPE;

    private Stat stat;

}
