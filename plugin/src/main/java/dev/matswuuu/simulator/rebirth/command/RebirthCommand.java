package dev.matswuuu.simulator.rebirth.command;

import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;

public class RebirthCommand extends BukkitCommand {

    public RebirthCommand() {
        super("rebirth");
        setAliases(CommandUtils.getAllAliases("rebirth"));
        addSubCommand(new SetRebirthCommand());
    }

}
