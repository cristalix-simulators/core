package dev.matswuuu.simulator.upgrade.handler.player;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.upgrade.PlayerUpgradeContext;
import dev.matswuuu.simulator.upgrade.config.StatUpgrade;
import dev.matswuuu.simulator.upgrade.handler.UpgradeHandler;

public class StatUpgradeHandler implements UpgradeHandler<
        PlayerUpgradeContext<SimulatorPlayer>,
        StatUpgrade> {

    @Override
    public void upgrade(PlayerUpgradeContext<SimulatorPlayer> context,
                        StatUpgrade upgrade) {

    }

    @Override
    public Description getDescription(PlayerUpgradeContext<SimulatorPlayer> context,
                                      StatUpgrade previousUpgrade,
                                      StatUpgrade nextUpgrade) {
        String displayName = nextUpgrade.getStat().getDisplayName();
        String previousValue = previousUpgrade == null
                ? "0" : previousUpgrade.getStat().getDisplayValue();
        String nextValue = nextUpgrade.getStat().getDisplayValue();

        return Description.builder()
                .displayName(displayName)
                .info("§a%s §7\uE430 §a%s".formatted(previousValue, nextValue))
                .build();
    }

}
