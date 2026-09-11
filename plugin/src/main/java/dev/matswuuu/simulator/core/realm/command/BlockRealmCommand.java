package dev.matswuuu.simulator.core.realm.command;

import dev.matswuuu.simulator.util.CommandUtils;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmInfo;
import ru.cristalix.core.realm.RealmStatus;

public class BlockRealmCommand extends BukkitCommand {

    private final IRealmService realmService;

    public BlockRealmCommand(IRealmService realmService) {
        super("block-realm");
        setAliases(CommandUtils.getAllAliases("block-realm"));
        this.realmService = realmService;
        setPermission("simulator.block-realm");
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        RealmInfo realmInfo = realmService.getCurrentRealmInfo();
        boolean blocked = realmInfo.getStatus() == RealmStatus.WAITING_FOR_PLAYERS;
        realmInfo.setStatus(blocked ? RealmStatus.RESTARTING : RealmStatus.WAITING_FOR_PLAYERS);
        execution.getSender().sendMessage(
                (blocked ? "Blocked realm " : "Unblocked realm ") + realmInfo.getRealmId());
    }

}
