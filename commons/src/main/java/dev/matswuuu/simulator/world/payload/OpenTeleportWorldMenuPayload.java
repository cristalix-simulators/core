package dev.matswuuu.simulator.world.payload;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.world.WorldEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenTeleportWorldMenuPayload {

    private List<WorldData> worlds;

    @Data
    public static class WorldData {

        private String id;
        private String displayName;
        private String description;
        private TextureDisplay previewTexture;
        private boolean available;
        private Map<String, List<WorldEntity>> entities;

    }

}
