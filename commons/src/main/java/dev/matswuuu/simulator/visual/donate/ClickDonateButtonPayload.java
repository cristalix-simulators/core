package dev.matswuuu.simulator.visual.donate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClickDonateButtonPayload {

    private UUID buttonId;

}
