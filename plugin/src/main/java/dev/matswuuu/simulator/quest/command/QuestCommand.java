package dev.matswuuu.simulator.quest.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestMenu;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class QuestCommand extends BukkitCommand {

    private final QuestMenu questMenu;

    public QuestCommand(QuestMenu questMenu) {
        super("quests");
        setAliases(CommandUtils.getAllAliases("quests"));
        this.questMenu = questMenu;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        questMenu.open(simulatorPlayer);
    }

}
