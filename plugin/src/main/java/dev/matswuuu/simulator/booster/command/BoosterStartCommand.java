package dev.matswuuu.simulator.booster.command;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.booster.BoosterService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.EnumArgument;
import ru.cristalix.core.commander.argument.FloatArgument;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.argument.StringArgument;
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
    private final IntegerArgument durationArgument = IntegerArgument.builder()
            .name("duration-minutes")
            .build();
    private final StringArgument buffArgument = StringArgument.builder()
            .name("buff")
            .build();
    private final FloatArgument valueArgument = FloatArgument.builder()
            .name("value")
            .build();

    private final BoosterService boosterService;

    public BoosterStartCommand(BoosterService boosterService) {
        super("booster-start");
        setAliases(CommandUtils.getAllAliases("booster-start"));
        this.boosterService = boosterService;
        setPermission("simulator.booster.start");
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(nameArgument, typeArgument, durationArgument, buffArgument, valueArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (simulatorPlayer == null) return;

        Booster booster = Booster.builder()
                .name(execution.getArgumentValue(nameArgument))
                .type(execution.getArgumentValue(typeArgument))
                .buyer(simulatorPlayer.getId())
                .buff(execution.getArgumentValue(buffArgument))
                .value(execution.getArgumentValue(valueArgument))
                .startTime(0)
                .endTime(execution.getArgumentValue(durationArgument) * 60_000L)
                .build();
        boosterService.startBooster(simulatorPlayer, booster);
    }

}
