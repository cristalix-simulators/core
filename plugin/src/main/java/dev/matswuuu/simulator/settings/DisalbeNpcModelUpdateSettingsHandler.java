package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.IFlexibleNPCManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.entity.Player;

public class DisalbeNpcModelUpdateSettingsHandler
        implements UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings> {

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isDisableNpcModel() != currentSettings.isDisableNpcModel();
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        IFlexibleNPCManager flexibleNPCManager = Wada.get().getFlexibleNPCManager();
        Player player = simulatorPlayer.getPlayer();

        for (FlexibleNPC npc : flexibleNPCManager.getNpcById().values()) {
            npc.getProvider().updateView(player);
        }
    }

}
