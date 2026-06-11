package dev.matswuuu.simulator.player.inventory;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenPlayerInventoryPayload {

    private UUID playerId;
    private String playerName;
    private Map<String, String> skinTextures;

}
