package dev.matswuuu.simulator.booster.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class BoosterStopPayload extends BoosterPayload {

    private String queueId;
    private String response;

    public BoosterStopPayload(String queueId) {
        this.queueId = queueId;
    }

}
