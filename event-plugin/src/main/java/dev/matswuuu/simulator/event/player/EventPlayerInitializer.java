package dev.matswuuu.simulator.event.player;

import com.destroystokyo.paper.profile.PlayerProfile;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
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
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.util.ProfileUtil;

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

    public abstract EventPlayerMetadata getPlayerMetadata(Player player);

    public void addKeyBindings(KeyBinding... keyBindings) {
        this.keyBindings.addAll(Arrays.asList(keyBindings));
    }

    public void initializePlayer(T eventPlayer) {
        Player player = eventPlayer.getPlayer();
        player.setHealth(player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.setGameMode(GameMode.ADVENTURE);

        PlayerUtils.changeLockState(player, true);
        player.teleport(worldService.getNextSpawnLocation());
        resourcePackService.setResourcePack(player);

        Wada.get().getKeyBindingManager().add(player, keyBindings);
    }

    public void initializeMods(T eventPlayer) {
        eventPlayer.setModsLoaded(true);
        visualObjectService.refreshVisualObjects(eventPlayer);
    }

}
