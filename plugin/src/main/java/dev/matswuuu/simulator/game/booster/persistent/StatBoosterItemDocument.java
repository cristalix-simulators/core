package dev.matswuuu.simulator.game.booster.persistent;

import dev.matswuuu.simulator.game.booster.StatBoosterItem;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatBoosterItemDocument extends BoosterItemDocument<StatBoosterItem> {

    @Override
    protected StatBoosterItem read() {
        return new StatBoosterItem();
    }

}
