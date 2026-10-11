package dev.matswuuu.simulator.config.command;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.util.CommandUtils;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.concurrent.ExecutorService;

@Slf4j
public class ReloadConfigCommand extends BukkitCommand {

    private final ExecutorService executor;
    private final ConfigurationService configService;

    public ReloadConfigCommand(ExecutorService executor,
                               ConfigurationService configService) {
        super("config");
        setAliases(CommandUtils.getAllAliases("config"));
        this.executor = executor;
        this.configService = configService;
        setPermission("simulator.config.reload");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        long start = System.currentTimeMillis();
        configService.reload(executor, MinecraftServer.SERVER::postToMainThread)
                .whenComplete((_, ex) -> {
                    if (ex != null) {
                        log.error("\"Unexpected error occurred during reloading config", ex);
                        execution.getSender().sendMessage("Unexpected error occurred during reloading config");
                        return;
                    }

                    long end = System.currentTimeMillis();
                    execution.getSender().sendMessage("Reloaded config in %sms".formatted(end - start));
                });
    }

}
