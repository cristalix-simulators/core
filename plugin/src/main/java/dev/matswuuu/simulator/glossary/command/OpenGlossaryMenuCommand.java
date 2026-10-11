package dev.matswuuu.simulator.glossary.command;

import dev.matswuuu.simulator.glossary.GlossaryMenu;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class OpenGlossaryMenuCommand extends BukkitCommand {

    private final GlossaryMenu glossaryMenu;

    public OpenGlossaryMenuCommand(GlossaryMenu glossaryMenu) {
        super("glossary");
        setAliases(CommandUtils.getAllAliases("glossary"));
        this.glossaryMenu = glossaryMenu;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        glossaryMenu.open(simulatorPlayer);
    }

}