package dev.matswuuu.simulator.player;

import lombok.Data;

@Data
public abstract class SimulatorPlayerSettings {

    private boolean hidePlayers = true;
    private Hide auras = Hide.NONE;
    private Hide pets = Hide.NONE;
    private double speedMultiplier = 1;

    public enum Hide {
        NONE,
        SELF,
        OTHER,
        ALL
    }

}
