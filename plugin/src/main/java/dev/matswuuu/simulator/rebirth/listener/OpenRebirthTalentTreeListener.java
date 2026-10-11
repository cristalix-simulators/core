package dev.matswuuu.simulator.rebirth.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.talent.TalentService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class OpenRebirthTalentTreeListener implements PayloadListener<Void> {

    private final TalentService talentService;

    public OpenRebirthTalentTreeListener(TalentService talentService) {
        this.talentService = talentService;
    }

    @Override
    public @NotNull String getChannel() {
        return "sim:reborn-tree-r";
    }

    @Override
    public void onMessage(@NotNull Player player, Void payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        talentService.open(simulatorPlayer);
    }

}
