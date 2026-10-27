package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.util.PlayerUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.EntityPlayer;
import net.minecraft.server.v1_12_R1.IChatBaseComponent;
import net.minecraft.server.v1_12_R1.PacketPlayOutPlayerInfo;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.spectate.ISpectateService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
public class PlayerVisibilityService implements UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings> {

    public static final long TAB_SYNC_INTERVAL_TICKS = 20;

    private final Plugin plugin;
    private final ISpectateService spectateService;

    // viewer -> targets hidden by this service whose tab entries we keep alive manually,
    // because the server skips tab packets for players the viewer cannot see
    private final Map<UUID, Set<UUID>> hiddenTargets = new HashMap<>();
    private final Map<UUID, IChatBaseComponent> lastListNames = new HashMap<>();

    public PlayerVisibilityService(Plugin plugin,
                                   ISpectateService spectateService) {
        this.plugin = plugin;
        this.spectateService = spectateService;
    }

    public void hide(Player viewer, Player target) {
        if (viewer.equals(target)) {
            return;
        }
        viewer.hidePlayer(plugin, target);
        hiddenTargets.computeIfAbsent(viewer.getUniqueId(), _ -> new HashSet<>()).add(target.getUniqueId());
        sendTabEntry(viewer, target);
    }

    public void show(Player viewer, Player target) {
        if (viewer.equals(target)) {
            return;
        }
        Set<UUID> targets = hiddenTargets.get(viewer.getUniqueId());
        if (targets != null) {
            targets.remove(target.getUniqueId());
        }
        viewer.showPlayer(plugin, target);
    }

    public void applySettings(SimulatorPlayer simulatorPlayer) {
        applySettings(simulatorPlayer, simulatorPlayer.getSettings());
    }

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isHidePlayers() != currentSettings.isHidePlayers();
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        applySettings(simulatorPlayer, settings);
    }

    public void applySettings(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        Player player = simulatorPlayer.getPlayer();
        if (player == null) {
            return;
        }
        boolean hide = settings.isHidePlayers();

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) {
                continue;
            }
            if (hide) {
                hide(player, other);
            } else if (!spectateService.isSpectating(other.getUniqueId())) {
                show(player, other);
            }
        }
    }

    public void handleJoin(Player joining) {
        SimulatorPlayer joiningSim = joining.getBungeePlayer();
        boolean joinerHides = joiningSim != null && joiningSim.getSettings().isHidePlayers();

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(joining)) {
                continue;
            }
            if (joinerHides) {
                hide(joining, other);
            } else if (joiningSim != null && spectateService.isSpectating(other.getUniqueId())) {
                hide(joining, other);
            }

            SimulatorPlayer otherSim = other.getBungeePlayer();
            if (otherSim != null && otherSim.getSettings().isHidePlayers()) {
                hide(other, joining);
            }
        }

        // PlayerJoinEvent fires before the server sends the initial tab list,
        // so resend hidden entries once the join has fully completed
        Bukkit.getScheduler().runTask(plugin, () -> resendHiddenTabEntries(joining));
    }

    public void handleQuit(Player quitting) {
        UUID quittingId = quitting.getUniqueId();
        hiddenTargets.remove(quittingId);
        lastListNames.remove(quittingId);

        // The server only sends REMOVE_PLAYER to viewers that can see the quitting player
        for (Map.Entry<UUID, Set<UUID>> entry : hiddenTargets.entrySet()) {
            if (!entry.getValue().remove(quittingId)) {
                continue;
            }
            Player viewer = Bukkit.getPlayer(entry.getKey());
            if (viewer != null) {
                sendTabPacket(viewer, quitting, PacketPlayOutPlayerInfo.EnumPlayerInfoAction.REMOVE_PLAYER);
            }
        }
    }

    // List name updates (e.g. async ones from the core TabService) are not sent to viewers that cannot see the target
    public void syncListNames() {
        for (Player target : Bukkit.getOnlinePlayers()) {
            IChatBaseComponent listName = PlayerUtils.getPlayer(target).listName;
            UUID targetId = target.getUniqueId();
            if (lastListNames.containsKey(targetId) && Objects.equals(lastListNames.get(targetId), listName)) {
                continue;
            }
            lastListNames.put(targetId, listName);

            for (Map.Entry<UUID, Set<UUID>> entry : hiddenTargets.entrySet()) {
                if (!entry.getValue().contains(targetId)) {
                    continue;
                }
                Player viewer = Bukkit.getPlayer(entry.getKey());
                if (viewer != null) {
                    sendTabPacket(viewer, target, PacketPlayOutPlayerInfo.EnumPlayerInfoAction.UPDATE_DISPLAY_NAME);
                }
            }
        }
    }

    private void resendHiddenTabEntries(Player player) {
        if (!player.isOnline()) {
            return;
        }
        UUID playerId = player.getUniqueId();
        Set<UUID> ownTargets = hiddenTargets.getOrDefault(playerId, Set.of());

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) {
                continue;
            }
            if (ownTargets.contains(other.getUniqueId())) {
                sendTabEntry(player, other);
            }
            Set<UUID> otherTargets = hiddenTargets.get(other.getUniqueId());
            if (otherTargets != null && otherTargets.contains(playerId)) {
                sendTabEntry(other, player);
            }
        }
    }

    private void sendTabEntry(Player viewer, Player target) {
        sendTabPacket(viewer, target, PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER);
    }

    private void sendTabPacket(Player viewer, Player target, PacketPlayOutPlayerInfo.EnumPlayerInfoAction action) {
        try {
            EntityPlayer handle = PlayerUtils.getPlayer(target);
            PlayerUtils.send(viewer, new PacketPlayOutPlayerInfo(action, handle));
        } catch (Exception e) {
            log.error("Failed to send tab entry. action={}, viewer={}, target={}",
                    action, viewer.getName(), target.getName(), e);
        }
    }
}
