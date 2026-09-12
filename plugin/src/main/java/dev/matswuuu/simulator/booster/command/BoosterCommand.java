package dev.matswuuu.simulator.booster.command;

import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;

public class BoosterCommand extends BukkitCommand {

    public BoosterCommand(BoosterService boosterService) {
        super("booster");
        setAliases(CommandUtils.getAllAliases("booster"));
        addSubCommand(new BoosterStartCommand(boosterService));
        addSubCommand(new BoosterStopCommand(boosterService));
        addSubCommand(new BoosterThxCommand(boosterService));
    }

}
