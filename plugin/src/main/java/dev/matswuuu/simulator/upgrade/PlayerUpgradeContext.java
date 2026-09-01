package dev.matswuuu.simulator.upgrade;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PlayerUpgradeContext<T extends SimulatorPlayer> extends UpgradeContext {

    private final T simulatorPlayer;

    public PlayerUpgradeContext(T simulatorPlayer) {
        this.simulatorPlayer = simulatorPlayer;
    }

}
