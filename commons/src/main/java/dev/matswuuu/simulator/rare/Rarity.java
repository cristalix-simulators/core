package dev.matswuuu.simulator.rare;

import lombok.Getter;

@Getter
public enum Rarity {
    COMMON("§7", "Обычная"),
    RARE("¨2a65bd", "Редкая"),
    EPIC("¨7e4aec", "Эпическая"),
    LEGENDARY("¨ffc942", "Легендарная"),
    MYTHIC("¨e73d4b", "Мифическая"),
    SECRET("¨8cb8ff", "Секретная");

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
