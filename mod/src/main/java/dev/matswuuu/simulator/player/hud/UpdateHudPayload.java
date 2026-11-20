package dev.matswuuu.simulator.player.hud;

import com.google.gson.annotations.SerializedName;
import com.google.gson.JsonElement;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UpdateHudPayload {

    @SerializedName("data")
    private Map<String, JsonElement> data;

}
