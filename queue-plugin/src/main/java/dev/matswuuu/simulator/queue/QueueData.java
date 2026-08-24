package dev.matswuuu.simulator.queue;

import ru.cristalix.core.realm.RealmId;

import java.util.Map;
import java.util.UUID;

public record QueueData(UUID playerId,
                        int priority,
                        Map<String, String> transferProperties) {

    public RealmId getTargetRealm() {
        String realm = transferProperties.get(QueueTransferKeys.TARGET_REALM);
        return realm == null ? null : RealmId.of(realm);
    }

    public long getAllowTime() {
        return Long.parseLong(transferProperties.getOrDefault(QueueTransferKeys.ALLOW_TIME, "0"));
    }

}
