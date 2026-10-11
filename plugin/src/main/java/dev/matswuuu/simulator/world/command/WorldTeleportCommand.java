package dev.matswuuu.simulator.world.command;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.BooleanArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class WorldTeleportCommand extends BukkitCommand {

    private final StringArgument worldArgument = StringArgument.builder()
            .name("world")
            .required(false)
            .build();
    private final SimulatorWorldService worldService;

    public WorldTeleportCommand(SimulatorWorldService worldService) {
        super("world");
        setAliases(CommandUtils.getAllAliases("world", "spawn"));
        this.worldService = worldService;
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(worldArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = execution.getArgumentValue(worldArgument);

        worldService.getWorld(worldId)
                .ifPresentOrElse(world -> {
                    if (worldService.isAvailable(simulatorPlayer, world)) {
                        worldService.teleport(simulatorPlayer, world);
                    }
                }, () -> {
                    SimulatorWorld world = simulatorPlayer.getCurrentWorld();
                    if (worldService.isAvailable(simulatorPlayer, world)) {
                        worldService.teleport(simulatorPlayer, world);
                    }
                });
    }

}
