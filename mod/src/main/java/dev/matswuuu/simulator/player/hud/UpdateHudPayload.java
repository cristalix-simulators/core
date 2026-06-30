package dev.matswuuu.simulator.player.hud;

import com.google.gson.JsonElement;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UpdateHudPayload {

    private Map<String, JsonElement> data;

}
