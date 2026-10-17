package dev.matswuuu.simulator.player;

import lombok.Data;

@Data
public class SimulatorPlayerSettings {

    private boolean hidePlayers = true;
    private boolean hidePinnedQuestsOnNotifications = true;
    private boolean hideDecorativeBlocks;
    /**
     * Hides decorative NPC visuals for this player. Visual only: interaction with a
     * hidden NPC keeps working, and every server-side NPC state is untouched.
     */
    private boolean hideDecorativeNpc;

    /**
     * Drops the model resource of decorative NPCs so they render from the player
     * profile instead. Visual only, same as {@link #hideDecorativeNpc}.
     */
    private boolean disableNpcModel;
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
