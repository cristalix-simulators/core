package dev.matswuuu.simulator.rare;

import lombok.Getter;

@Getter
public enum Rarity {
    COMMON("§7", "Обычная"),
    RARE("§9", "Редкая"),
    EPIC("§5", "Эпическая"),
    LEGENDARY("§e", "Легендарная"),
    MYTHIC("§c", "Мифическая"),
    SECRET("§b", "Секретная");

    private final String textColor;
    private final String displayName;

    Rarity(String textColor, String displayName) {
        this.textColor = textColor;
        this.displayName = displayName;
    }

    public String getColoredDisplayName() {
        return getTextColor() + getDisplayName();
    }

}
