package dev.matswuuu.simulator.guide.command;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class StartGuideCommand extends BukkitCommand {

    private final GuideService guideService;

    public StartGuideCommand(GuideService guideService) {
        super("start");
        setAliases(CommandUtils.getAllAliases("start"));
        this.guideService = guideService;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        guideService.startGuide(simulatorPlayer);
    }

}
