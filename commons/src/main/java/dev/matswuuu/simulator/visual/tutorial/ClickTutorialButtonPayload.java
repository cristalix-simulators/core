package dev.matswuuu.simulator.visual.tutorial;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClickTutorialButtonPayload {

    private UUID buttonId;

}
