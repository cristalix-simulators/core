package dev.matswuuu.simulator.player;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

@Data
public class SimulatorPlayerSettings {

    @SerializedName("hidePlayers")
    private boolean hidePlayers = true;
    @SerializedName("hidePinnedQuestsOnNotifications")
    private boolean hidePinnedQuestsOnNotifications = true;
    @SerializedName("hideDecorativeBlocks")
    private boolean hideDecorativeBlocks;
    /**
     * Hides decorative NPC visuals for this player. Visual only: interaction with a
     * hidden NPC keeps working, and every server-side NPC state is untouched.
     */
    @SerializedName("hideDecorativeNpc")
    private boolean hideDecorativeNpc;

    /**
     * Drops the model resource of decorative NPCs so they render from the player
     * profile instead. Visual only, same as {@link #hideDecorativeNpc}.
     */
    @SerializedName("disableNpcModel")
    private boolean disableNpcModel;

    /**
     * Hides every visual hint on the client: tutorial hints, world hints and guide
     * path arrows, markers and waypoint arrows. Visual only, guide progress is untouched.
     */
    @SerializedName("hideHints")
    private boolean hideHints;
    @SerializedName("auras")
    private Hide auras = Hide.NONE;
    @SerializedName("pets")
    private Hide pets = Hide.NONE;
    @SerializedName("speedMultiplier")
    private double speedMultiplier = 1;

    public enum Hide {
        @SerializedName("NONE")
        NONE,
        @SerializedName("SELF")
        SELF,
        @SerializedName("OTHER")
        OTHER,
        @SerializedName("ALL")
        ALL
    }

}
