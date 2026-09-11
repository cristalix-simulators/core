package dev.matswuuu.simulator.guide.command;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class SkipGuideCommand extends BukkitCommand {

    private final GuideService guideService;

    public SkipGuideCommand(GuideService guideService) {
        super("skip");
        setAliases(CommandUtils.getAllAliases("skip"));
        this.guideService = guideService;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        guideService.skipGuide(simulatorPlayer);
    }

}
