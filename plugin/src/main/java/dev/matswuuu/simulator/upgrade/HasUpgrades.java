package dev.matswuuu.simulator.upgrade;

import dev.matswuuu.simulator.upgrade.config.Upgrade;

import java.util.Set;

public interface HasUpgrades {

    Set<Upgrade> getUpgrades();

}
