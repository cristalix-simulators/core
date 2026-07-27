package dev.matswuuu.simulator.rebirth;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class OpenRebirthMenuPayload {

    private int currentRebirth;
    private long approximateRebirthLeftMillis;

}
