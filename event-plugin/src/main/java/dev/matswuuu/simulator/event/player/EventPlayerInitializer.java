package dev.matswuuu.simulator.event.player;

import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.event.world.EventWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.keybinding.data.KeyBinding;
import lombok.Getter;
import net.minecraft.server.v1_12_R1.EntityPlayer;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public abstract class EventPlayerInitializer<T extends EventPlayer> {

    private final List<KeyBinding> keyBindings = new ArrayList<>();
    @Getter
    private final String bindCategory;

    protected final EventWorldService worldService;
    protected final ResourcePackService resourcePackService;
    protected final VisualObjectService visualObjectService;

    protected EventPlayerInitializer(String bindCategory,
                                     EventWorldService worldService,
                                     ResourcePackService resourcePackService,
                                     VisualObjectService visualObjectService) {
        this.bindCategory = bindCategory;
        this.worldService = worldService;
        this.resourcePackService = resourcePackService;
        this.visualObjectService = visualObjectService;
    }

    public abstract T createPlayer(UUID playerId);

    public void addKeyBindings(KeyBinding... keyBindings) {
        this.keyBindings.addAll(Arrays.asList(keyBindings));
    }

    public void initializePlayer(T eventPlayer) {
        Player player = eventPlayer.getPlayer();
        player.setHealth(player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.setGameMode(GameMode.ADVENTURE);

        PlayerUtils.changeLockState(player, false);
        player.teleport(worldService.getNextSpawnLocation());
        resourcePackService.setResourcePack(player);

        Wada.get().getKeyBindingManager().add(player, keyBindings);
    }

    public void initializeMods(T eventPlayer) {
        eventPlayer.setModsLoaded(true);
        Player player = eventPlayer.getPlayer();

        Collection<WorldVisualObject> viewedObjects = visualObjectService.getWorldObjects(eventPlayer);
        visualObjectService.removeViewers(Set.of(eventPlayer), viewedObjects);

        Set<WorldVisualObject> visualObjects = WorldVisualObject.getVisibleChunks(player).stream()
                .flatMap(chunk -> visualObjectService.getWorldObjects(chunk, eventPlayer).stream())
                .collect(Collectors.toSet());
        visualObjectService.addViewers(Set.of(eventPlayer), visualObjects);
    }

}
