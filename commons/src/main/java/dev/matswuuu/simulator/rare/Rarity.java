package dev.matswuuu.simulator.rare;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.Getter;

@Getter
public enum Rarity {
    @SerializedName("COMMON")
    COMMON("§7", SimulatorI18n.RARITY_COMMON, SimulatorI18n.RARITY_COMMON_COLORED),
    @SerializedName("RARE")
    RARE("¨2a65bd", SimulatorI18n.RARITY_RARE, SimulatorI18n.RARITY_RARE_COLORED),
    @SerializedName("EPIC")
    EPIC("¨7e4aec", SimulatorI18n.RARITY_EPIC, SimulatorI18n.RARITY_EPIC_COLORED),
    @SerializedName("LEGENDARY")
    LEGENDARY("¨ffc942", SimulatorI18n.RARITY_LEGENDARY, SimulatorI18n.RARITY_LEGENDARY_COLORED),
    @SerializedName("MYTHIC")
    MYTHIC("¨e73d4b", SimulatorI18n.RARITY_MYTHIC, SimulatorI18n.RARITY_MYTHIC_COLORED),
    @SerializedName("SECRET")
    SECRET("¨8cb8ff", SimulatorI18n.RARITY_SECRET, SimulatorI18n.RARITY_SECRET_COLORED);

    private final String textColor;
    private final String displayKey;
    private final String coloredDisplayKey;

    Rarity(String textColor, String displayKey, String coloredDisplayKey) {
        this.textColor = textColor;
        this.displayKey = displayKey;
        this.coloredDisplayKey = coloredDisplayKey;
    }

    public String getDisplayName() {
        return SimulatorI18n.of(displayKey);
    }

    public String getColoredDisplayName() {
        return SimulatorI18n.of(coloredDisplayKey);
    }

}
