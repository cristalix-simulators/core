package dev.matswuuu.simulator.lootbox.option;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class SpeedRollOption extends LootBoxOption {

    public static final String TYPE = "speed-roll";

    @SerializedName("speed")
    private RollSpeed speed;

    public enum RollSpeed {
        @SerializedName("DEFAULT")
        DEFAULT(SimulatorI18n.LOOTBOX_SPEED_DEFAULT),
        @SerializedName("FAST")
        FAST(SimulatorI18n.LOOTBOX_SPEED_FAST),
        @SerializedName("AUTO")
        AUTO(SimulatorI18n.LOOTBOX_SPEED_AUTO);

        private final String displayKey;

        RollSpeed(String displayKey) {
            this.displayKey = displayKey;
        }

        public String getDisplayName() {
            return SimulatorI18n.of(displayKey);
        }
    }

}
