package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.IFlexibleNPCManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class HideDecorativeNpcUpdateSettingsHandler
        implements UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings> {

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isHideDecorativeNpc() != currentSettings.isHideDecorativeNpc();
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        IFlexibleNPCManager flexibleNPCManager = Wada.get().getFlexibleNPCManager();
        Player player = simulatorPlayer.getPlayer();
        World world = player.getLocation().getWorld();

        for (FlexibleNPC npc : flexibleNPCManager.getNpcById().values()) {
            if (npc.getLocation().getWorld() != world || !npc.getWhoView().contains(player)) continue;

            npc.remove(player);
            npc.send(player);
        }
    }

}
