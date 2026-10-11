package dev.matswuuu.simulator.game.booster.config;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.booster.StatBoosterItem;
import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatBoosterItemDefinition extends BoosterItemDefinition {

    @Valid
    @NotNull
    private Stat stat;

    @Override
    public boolean supports(GameObject object) {
        if (!(object instanceof StatBoosterItem)) {
            return false;
        }
        return super.supports(object);
    }
}
