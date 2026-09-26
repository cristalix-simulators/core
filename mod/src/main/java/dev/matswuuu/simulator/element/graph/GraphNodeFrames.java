package dev.matswuuu.simulator.element.graph;

import lombok.Getter;

/**
 * Node frame textures per state, extracted from {@code wada-mod.jar} node style.
 */
@Getter
public class GraphNodeFrames {

    private String locked;
    private String excluded;
    private String available;
    private String affordable;
    private String unlocked;

    public GraphNodeFrames setLocked(String locked) {
        this.locked = locked;
        return this;
    }

    public GraphNodeFrames setExcluded(String excluded) {
        this.excluded = excluded;
        return this;
    }

    public GraphNodeFrames setAvailable(String available) {
        this.available = available;
        return this;
    }

    public GraphNodeFrames setAffordable(String affordable) {
        this.affordable = affordable;
        return this;
    }

    public GraphNodeFrames setUnlocked(String unlocked) {
        this.unlocked = unlocked;
        return this;
    }

    public boolean isEmpty() {
        return available == null && locked == null && excluded == null
                && affordable == null && unlocked == null;
    }

    public String frameFor(GraphNodeState state) {
        if (state == null) {
            return available;
        }
        switch (state) {
            case LOCKED:
                return locked != null ? locked : available;
            case EXCLUDED:
                return excluded != null ? excluded : locked;
            case AFFORDABLE:
                return affordable != null ? affordable : available;
            case PARTIAL:
            case MAXED:
                return unlocked != null ? unlocked : available;
            case AVAILABLE:
            default:
                return available;
        }
    }
}
