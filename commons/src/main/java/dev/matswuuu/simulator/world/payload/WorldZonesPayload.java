package dev.matswuuu.simulator.world.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Every zone of the player's current world, pushed by the server on world change.
 *
 * <p>The client replaces its tracked set wholesale on each payload and reports enter/exit
 * transitions via {@link ZoneTransitionPayload}. Direction is strictly server to client.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorldZonesPayload {

    public static final String CHANNEL = "sim:world-zones";

    private String worldId;
    private List<ZoneData> zones = new ArrayList<>();

}
