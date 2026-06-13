package dev.matswuuu.simulator.config.command;

import dev.matswuuu.config.ConfigurationService;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

public class ReloadConfigCommand extends BukkitCommand {

    private final ConfigurationService configService;

    public ReloadConfigCommand(ConfigurationService configService) {
        super("config");
        this.configService = configService;
        setPermission("simulator.config.reload");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        configService.reload();
        execution.getSender().sendMessage("Reloaded config");
    }

}
