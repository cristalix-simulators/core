package dev.matswuuu.simulator.rebirth;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Data
public class OpenRebirthMenuPayload {

    public static final int MAX_REBIRTH = Integer.MAX_VALUE;

    private int currentRebirth;
    private long approximateRebirthLeftMillis;
    private Requirement mainRequirement;
    private List<Requirement> requirements;
    private List<Upgrade> upgrades;

    @Setter
    @Getter
    public static class Requirement {

        private String displayName;
        private String details;
        private double progress;

    }

    @Setter
    @Getter
    public static class Upgrade {

        private String displayName;
        private String displayValue;

    }

}
