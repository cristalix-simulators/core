package dev.matswuuu.simulator.world.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * An incremental change to the client's zone set for {@link #worldId}, pushed by the server when a
 * zone is registered or unregistered at runtime.
 *
 * <p>Unlike {@link WorldZonesPayload}, this does not replace the tracked set: {@link #added} zones
 * replace a tracked zone with the same name or are appended, and {@link #removed} names are dropped
 * without the client reporting an exit (the server already handled it). The client ignores the
 * payload if it is for another world than the one it currently tracks. Direction is strictly
 * server to client.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoneUpdatePayload {

    public static final String CHANNEL = "sim:zone-update";

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("added")
    private List<ZoneData> added = new ArrayList<>();
    @SerializedName("removed")
    private List<String> removed = new ArrayList<>();

}
