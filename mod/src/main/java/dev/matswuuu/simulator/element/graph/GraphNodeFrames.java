package dev.matswuuu.simulator.element.graph;

/**
 * Node frame textures per state, extracted from {@code wada-mod.jar} node style.
 */
public class GraphNodeFrames {

    private String locked;
    private String excluded;
    private String available;
    private String affordable;
    private String unlocked;

    public String getLocked() {
        return locked;
    }

    public GraphNodeFrames setLocked(String locked) {
        this.locked = locked;
        return this;
    }

    public String getExcluded() {
        return excluded;
    }

    public GraphNodeFrames setExcluded(String excluded) {
        this.excluded = excluded;
        return this;
    }

    public String getAvailable() {
        return available;
    }

    public GraphNodeFrames setAvailable(String available) {
        this.available = available;
        return this;
    }

    public String getAffordable() {
        return affordable;
    }

    public GraphNodeFrames setAffordable(String affordable) {
        this.affordable = affordable;
        return this;
    }

    public String getUnlocked() {
        return unlocked;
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
