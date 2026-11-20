package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.IFlexibleNPCManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.entity.Player;

public class DisableNpcModelUpdateSettingsHandler extends HideDecorativeNpcUpdateSettingsHandler {

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isDisableNpcModel() != currentSettings.isDisableNpcModel();
    }

}
