package dev.matswuuu.simulator.world.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class OpenTeleportWorldMenuPayload {

    @SerializedName("worlds")
    private List<WorldData> worlds;

    @Data
    public static class WorldData {

        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("description")
        private String description;
        @SerializedName("previewTexture")
        private TextureDisplay previewTexture;
        @SerializedName("available")
        private boolean available;

    }

}
