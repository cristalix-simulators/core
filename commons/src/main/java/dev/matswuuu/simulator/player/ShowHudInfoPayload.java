package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class ShowHudInfoPayload {

    private String id;
    private Display display;
    private String text;
    private Duration lifetime;

}
