package dev.matswuuu.simulator.player.hud;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UpdateHudPayload {

    private Map<String, Object> data;

}
