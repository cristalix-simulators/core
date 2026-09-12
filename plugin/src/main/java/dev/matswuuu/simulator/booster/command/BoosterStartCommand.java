package dev.matswuuu.simulator.booster.command;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.*;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public class BoosterStartCommand extends BukkitCommand {

    private final StringArgument nameArgument = StringArgument.builder()
            .name("name")
            .build();
    private final EnumArgument<Booster.Type> typeArgument = EnumArgument.<Booster.Type>builder()
            .name("type")
            .enumClass(Booster.Type.class)
            .build();
    private final TimeArgument durationArgument = TimeArgument.builder()
            .name("duration")
            .build();
    private final StringArgument buffArgument = StringArgument.builder()
            .name("buff")
            .build();
    private final FloatArgument valueArgument = FloatArgument.builder()
            .name("value")
            .build();

    private final BoosterService boosterService;

    public BoosterStartCommand(BoosterService boosterService) {
        super("start");
        setAliases(CommandUtils.getAllAliases("start"));
        this.boosterService = boosterService;
        setPermission("simulator.booster.start");
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(nameArgument, typeArgument, durationArgument, buffArgument, valueArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        Booster booster = Booster.builder()
                .name(execution.getArgumentValue(nameArgument))
                .type(execution.getArgumentValue(typeArgument))
                .buyer(simulatorPlayer.getId())
                .buff(execution.getArgumentValue(buffArgument))
                .value(execution.getArgumentValue(valueArgument))
                .startTime(0)
                .endTime(execution.getArgumentValue(durationArgument))
                .build();
        boosterService.startBooster(simulatorPlayer, booster);
    }

}
