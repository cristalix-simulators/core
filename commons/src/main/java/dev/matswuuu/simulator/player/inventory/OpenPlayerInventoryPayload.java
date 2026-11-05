package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.perk.Perk;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenPlayerInventoryPayload {

    @SerializedName("playerId")
    private UUID playerId;
    @SerializedName("playerName")
    private String playerName;
    @SerializedName("skinTextures")
    private Map<String, String> skinTextures;
    @SerializedName("perks")
    private Collection<Perk> perks;

}
