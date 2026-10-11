package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.game.perk.Perk;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenPlayerInventoryPayload {

    private UUID playerId;
    private String playerName;
    private Map<String, String> skinTextures;
    private Collection<Perk> perks;

}
