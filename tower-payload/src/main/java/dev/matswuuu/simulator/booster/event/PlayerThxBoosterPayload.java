package dev.matswuuu.simulator.booster.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class PlayerThxBoosterPayload extends BoosterPayload {

    private UUID playerId;
    private String response;

    public PlayerThxBoosterPayload(UUID playerId) {
        this.playerId = playerId;
    }

}
