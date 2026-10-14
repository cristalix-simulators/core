package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.util.PlayerUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.PacketPlayOutPlayerInfo;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.spectate.ISpectateService;

@Slf4j
public class PlayerVisibilityService implements UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings> {

    private final Plugin plugin;
    private final ISpectateService spectateService;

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
        restoreTabEntry(viewer, target);
    }

    public void show(Player viewer, Player target) {
        if (viewer.equals(target)) {
            return;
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
    }

    private void restoreTabEntry(Player viewer, Player target) {
        try {
            PlayerUtils.send(viewer, new PacketPlayOutPlayerInfo(
                    PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER,
                    PlayerUtils.getPlayer(target)));
        } catch (Exception e) {
            log.error("Failed to restore tab entry. viewer={}, target={}", viewer.getName(), target.getName(), e);
        }
    }
}
