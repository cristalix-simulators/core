package dev.matswuuu.simulator.core.realm;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import ru.cristalix.core.realm.RealmId;

import java.util.List;

@Data
public class RealmConfig {

    @Min(0)
    private int maxPlayers;
    private String groupName;
    @NotBlank
    private String readableName;
    private Boolean lobbyServer;
    private Integer extraSlots;
    private Boolean canReconnect;
    private List<String> realmScoreboard;
    private String[] servicedServers = {};
    private Double overflowMultiplier;
    private RealmId lobbyFallback;
    private RealmId save;
    private Boolean optimisticOnline;

}
