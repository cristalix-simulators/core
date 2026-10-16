package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface BoosterHandler {

    default boolean match(Booster booster) {
        return booster.getType() == getBoosterType();
    }

    Booster.Type getBoosterType();

    Collection<UUID> getPlayers(Booster booster);

    /**
     * Fast membership check for a single player, without materializing the whole player set.
     *
     * <p>The default implementation delegates to {@link #getPlayers(Booster)}, handlers with
     * a cheaper predicate (global buyout, single buyer) should override it. Used on the player
     * join path so a join stays O(active boosters) instead of O(active boosters x online).
     */
    default boolean isRelevant(UUID playerId, Booster booster) {
        return getPlayers(booster).contains(playerId);
    }

    CompletableFuture<gg.cristalix.wada.component.booster.data.Booster> buildBooster(Booster booster);

    /**
     * Brings an already running booster into effect for the given player, silently.
     *
     * <p>Called both when a booster starts and when a player joins while it runs, so it must not
     * announce anything. Use {@link #announceBooster(Collection, Booster)} for that.
     */
    void applyBooster(SimulatorPlayer simulatorPlayer, Booster booster);

    /**
     * Announces a booster that has just started to the given players.
     *
     * <p>Called once per started booster, never for a player joining an already running one.
     */
    default void announceBooster(Collection<Player> players, Booster booster) {
    }

    void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster);

    void extendBooster(SimulatorPlayer simulatorPlayer, Booster booster, long milliseconds);

}
