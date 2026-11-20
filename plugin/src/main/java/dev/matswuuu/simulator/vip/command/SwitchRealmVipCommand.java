package dev.matswuuu.simulator.vip.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.CommandUtils;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.IntegerArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.realm.RealmInfo;
import ru.cristalix.core.transfer.ITransferService;

public class SwitchRealmVipCommand extends BukkitCommand {

    private final IntegerArgument idArgument = new IntegerArgument("id");

    private final IRealmService realmService;
    private final ITransferService transferService;

    public SwitchRealmVipCommand(IRealmService realmService,
                                 ITransferService transferService) {
        super("realm");
        this.realmService = realmService;
        this.transferService = transferService;

        setAliases(CommandUtils.getAliases("realm"));
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(idArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) throws Exception {
        Player player = execution.getSender().getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (!simulatorPlayer.isVip()) {
            NotificationService.fail(simulatorPlayer, SimulatorI18n.VIP_REALM_NO_SUBSCRIPTION);
            return;
        }

        RealmId realmId = realmService.getCurrentRealmInfo().getRealmId();
        int targetId = execution.getArgumentValue(idArgument);
        RealmId targetRealm = RealmId.of(realmId.getTypeName(), targetId);

        RealmInfo realmInfo = realmService.getRealmById(targetRealm);
        if (realmInfo == null) {
            NotificationService.fail(simulatorPlayer, SimulatorI18n.VIP_REALM_NOT_FOUND, targetId);
            return;
        }

        transferService.transfer(simulatorPlayer.getId(), targetRealm);
    }

}
