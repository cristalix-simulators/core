package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Collection;

@FunctionalInterface
public interface PerkProvider<T extends SimulatorPlayer> {

    Collection<? extends Perk> createPerks(T simulatorPlayer);

}
