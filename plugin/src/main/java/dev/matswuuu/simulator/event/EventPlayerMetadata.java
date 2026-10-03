package dev.matswuuu.simulator.event;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import org.bukkit.entity.Player;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.util.ProfileUtil;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@Data
public class EventPlayerMetadata {

    private RealmId backRealmId;

    @JsonIgnore
    public void setBaseFrom(Player player) {
        PlayerProfile playerProfile = player.getPlayerProfile();
        String realmName = ProfileUtil.getProperties(playerProfile, "backRealmId");
        if (realmName != null) {
            setBackRealmId(RealmId.of(realmName));
        }
    }

}
