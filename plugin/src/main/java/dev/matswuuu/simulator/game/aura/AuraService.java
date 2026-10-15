package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.aura.IAuraManager;
import gg.cristalix.wada.component.aura.data.AuraTexture;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
public class AuraService {

    @SuppressWarnings("rawtypes")
    private final SimulatorPlayerService playerService;

    public AuraService(SimulatorPlayerService<?> playerService) {
        this.playerService = playerService;
    }

    public void setSelected(SimulatorPlayer simulatorPlayer,
                            Aura aura,
                            boolean selected) {
        log.info("setSelected: playerId={}, auraId={}, selected={}", simulatorPlayer.getId(), aura.getId(), selected);

        aura.setSelected(selected);

        Player player = simulatorPlayer.getPlayer();
        IAuraManager auraManager = Wada.get().getAuraManager();
        auraManager.removeEntityAura(player.getEntityId());

        if (selected) {
            simulatorPlayer.setActiveAura(aura);
            simulatorPlayer.invalidateStatCache();

            TextureDisplay display = aura.getTextureDisplay();
            var visualAura = gg.cristalix.wada.component.aura.data.Aura.builder()
                    .entity(player)
                    .animateTexture(display.getFrames(), display.getFps())
                    .texture(new AuraTexture(
                            display.getPath(),
                            display.getHash(),
                            display.getFrames(),
                            display.getFps()
                    ))
                    .bindOnlyToPlayer(true)
                    .build();
            auraManager.add(visualAura);
        } else {
            simulatorPlayer.setActiveAura(null);
        }
    }

    public void setLocked(SimulatorPlayer simulatorPlayer, Aura aura, boolean locked) {
        log.info("setLocked: playerId={}, auraId={}, locked={}", simulatorPlayer.getId(), aura.getId(), locked);
        aura.setLocked(locked);
    }

    @SuppressWarnings("unchecked")
    public void deleteAuras(SimulatorPlayer simulatorPlayer,
                            Collection<UUID> auraIds) {
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        auraIds = auraIds.stream()
                .map(inventory::<Aura>getItem)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(aura -> !aura.isLocked())
                .map(IdentifiableGameObject::getId)
                .collect(Collectors.toSet());

        playerService.takeItemsByIds(simulatorPlayer, auraIds);
        if (auraIds.contains(simulatorPlayer.getActiveAuraId())) {
            simulatorPlayer.setActiveAura(null);
            simulatorPlayer.invalidateStatCache();
            Player player = simulatorPlayer.getPlayer();
            Wada.get().getAuraManager().removeEntityAura(player.getEntityId());
        }
    }

}
