package dev.matswuuu.simulator.world.payload;

import dev.matswuuu.simulator.world.WorldEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RequestWorldEntitiesPayload {

    public static final String REQUEST = "sim:world-e-req";
    public static final String RESPONSE = "sim:world-e-res";

    private String worldId;
    private Map<String, List<WorldEntity>> entities;

    public RequestWorldEntitiesPayload(String worldId) {
        this.worldId = worldId;
    }

}