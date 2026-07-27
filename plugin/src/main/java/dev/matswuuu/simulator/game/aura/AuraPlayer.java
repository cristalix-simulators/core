package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuraPlayer {

    Player getPlayer();

    List<Aura> getAuras();

    default Optional<Aura> getAura(UUID id) {
        return getAuras().stream()
                .filter(aura -> aura.getId().equals(id))
                .findFirst();
    }

    Optional<Aura> getActiveAura();

    void setActiveAura(Aura activeAura);

}
