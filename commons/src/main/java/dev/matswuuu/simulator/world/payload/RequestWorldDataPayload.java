package dev.matswuuu.simulator.world.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.world.WorldEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RequestWorldDataPayload {

    public static final String REQUEST = "sim:world-d-req";
    public static final String RESPONSE = "sim:world-d-res";

    @SerializedName("worldId")
    private String worldId;
    @SerializedName("entities")
    private Map<String, List<WorldEntity>> entities = Collections.emptyMap();
    @SerializedName("requirements")
    private List<RequirementData> requirements = Collections.emptyList();

    public RequestWorldDataPayload(String worldId) {
        this.worldId = worldId;
    }

}