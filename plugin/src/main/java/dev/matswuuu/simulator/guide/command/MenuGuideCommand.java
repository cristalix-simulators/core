package dev.matswuuu.simulator.guide.command;

import dev.matswuuu.simulator.guide.GuideMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class MenuGuideCommand extends BukkitCommand {

    private final GuideMenu guideMenu;

    public MenuGuideCommand(GuideMenu guideMenu) {
        super("menu");
        setAliases(CommandUtils.getAllAliases("menu"));
        this.guideMenu = guideMenu;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        guideMenu.open(simulatorPlayer);
    }

}
