package dev.matswuuu.simulator.lootbox.option;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@EqualsAndHashCode(callSuper = true)
@Data
public class SpeedRollOption extends LootBoxOption {

    public static final String TYPE = "speed-roll";

    private RollSpeed speed;

    public enum RollSpeed {
        DEFAULT("Обычное"),
        FAST("Быстрое"),
        AUTO("Авто");

        @Getter
        private final String displayName;

        RollSpeed(String displayName) {
            this.displayName = displayName;
        }
    }

}
