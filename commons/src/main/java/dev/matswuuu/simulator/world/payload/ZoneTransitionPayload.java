package dev.matswuuu.simulator.world.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A client-observed zone transition.
 *
 * <p>Direction is strictly client to server, and the payload is a claim, not a fact: the server
 * re-checks the player's actual location against the named zone before acting on it, so a forged
 * or stale transition is dropped. {@code entered} is {@code true} for enter, {@code false} for
 * exit.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoneTransitionPayload {

    public static final String CHANNEL = "sim:zone-transition";

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("zoneName")
    private String zoneName;
    @SerializedName("entered")
    private boolean entered;

}
