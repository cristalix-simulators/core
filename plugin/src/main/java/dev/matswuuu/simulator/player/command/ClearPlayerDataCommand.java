package dev.matswuuu.simulator.player.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.CommandUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.confimation.data.Confirmation;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.sender.BukkitCommandSender;
import ru.cristalix.core.data.IPlayerDataService;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.database.nosql.INoSQLDatabase;

import java.util.UUID;

public class ClearPlayerDataCommand extends BukkitCommand {

    private final AsyncUserArgument targetArgument = AsyncUserArgument.builder()
            .name("target")
            .required(false)
            .build();

    public ClearPlayerDataCommand() {
        super("clear-data");
        setAliases(CommandUtils.getAllAliases("clear-data"));
        setPermission("simulator.clear-data");
        setArguments(targetArgument);
    }

    private UUID getTarget(BukkitCommandExecution execution) {
        BukkitCommandSender sender = execution.getSender();
        UUID target = execution.getArgumentValue(targetArgument);
        if (target == null && sender.isPlayer()) {
            return sender.getPlayer().getUniqueId();
        } else {
            throw new IllegalStateException("No target");
        }
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        BukkitCommandSender sender = execution.getSender();
        UUID target = getTarget(execution);

        if (sender.isPlayer()) {
            Confirmation confirmation = Confirmation.builder()
                    .message(SimulatorI18n.of(SimulatorI18n.PLAYER_DATA_CLEAR_CONFIRM, target))
                    .onPlayerChoice(confirmed -> {
                        if (confirmed) deleteData(target);
                    })
                    .build();
            Wada.get().getConfirmationDialog().show(confirmation, sender.getPlayer());
        } else {
            deleteData(target);
        }
    }

    private void deleteData(UUID target) {
        Player targetPlayer = Bukkit.getPlayer(target);
        if (targetPlayer != null) {
            targetPlayer.kickPlayer(SimulatorI18n.of(SimulatorI18n.PLAYER_DATA_CLEAR_KICK));
        }

        IPlayerDataService playerDataService = CoreApi.get().getService(IPlayerDataService.class);
        INoSQLDatabase database = playerDataService.getDatabase();
        IDocument query = database.createDocument()
                .put("id", target.toString());
        database.deleteFirst(playerDataService.getCollectionName(), query);
    }

}
