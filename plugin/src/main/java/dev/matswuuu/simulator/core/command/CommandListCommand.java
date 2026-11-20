package dev.matswuuu.simulator.core.command;

import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.Command;
import ru.cristalix.core.commander.IBukkitCommanderService;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.sender.BukkitCommandSender;
import ru.cristalix.core.commander.type.CommandExecutorType;

import java.util.Comparator;
import java.util.List;

/**
 * Lists every command registered in the {@link IBukkitCommanderService}, subcommands included,
 * as {@code <command name> - <required permission>}.
 */
public class CommandListCommand extends BukkitCommand {

    private final IBukkitCommanderService commanderService;

    public CommandListCommand(IBukkitCommanderService commanderService) {
        super("commands");
        setAliases(CommandUtils.getAllAliases("commands"));
        setPermission("simulator.commands");
        setAllowedExecutors(CommandExecutorType.PLAYER, CommandExecutorType.CONSOLE);
        this.commanderService = commanderService;
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        BukkitCommandSender sender = execution.getSender();
        List<BukkitCommand> commands = commanderService.getCommands().stream()
                .sorted(Comparator.comparing(Command::getName))
                .toList();

        sender.sendMessage("§7Commands (%d):".formatted(commands.size()));
        for (BukkitCommand command : commands) {
            print(sender, command, command.getName());
        }
    }

    private void print(BukkitCommandSender sender, Command<?, ?> command, String name) {
        String permission = command.getPermission();
        sender.sendMessage("§a%s §7- %s".formatted(name,
                permission == null || permission.isEmpty() ? "§cnone" : "§a" + permission));
        for (Command<?, ?> subCommand : command.getSubCommands()) {
            print(sender, subCommand, name + " " + subCommand.getName());
        }
    }

}
