package dev.matswuuu.simulator.element.graph;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * Frame textures of a node, one per state, with the fallbacks between them.
 *
 * <p>A state with no texture of its own falls back to {@code available}, which is the
 * base every other fallback chain ends at:
 * <ul>
 * <li>{@code MAXED} and {@code PARTIAL} look at {@code unlocked} first;</li>
 * <li>{@code AFFORDABLE} looks at {@code affordable} first;</li>
 * <li>{@code EXCLUDED} looks at {@code excluded} first, so with no texture of its own it
 * lands on {@code available} — deliberately, where an older quest-only implementation
 * fell back to {@code locked};</li>
 * <li>{@code LOCKED} looks at {@code locked} first;</li>
 * <li>{@code AVAILABLE} is the base itself and never falls back.</li>
 * </ul>
 *
 * <p>The setters are chained so a consumer assigns the five paths from its own settings
 * object one per line.
 */
@Getter
@Setter
@Accessors(chain = true)
public class GraphNodeFrames {

    private String locked;
    private String excluded;
    private String available;
    private String affordable;
    private String unlocked;

    public boolean isEmpty() {
        return available == null && locked == null && excluded == null
                && affordable == null && unlocked == null;
    }

    /** Texture for the state, falling back as the class javadoc describes. */
    public String forState(GraphNodeState state) {
        switch (state) {
            case MAXED:
            case PARTIAL:
                return or(unlocked, available);
            case AFFORDABLE:
                return or(affordable, available);
            case AVAILABLE:
                return available;
            case EXCLUDED:
                return or(excluded, available);
            default:
                return or(locked, available);
        }
    }

    /** Whether the state has a texture of its own, i.e. it is not one of the fallbacks. */
    public boolean hasOwn(GraphNodeState state) {
        switch (state) {
            case MAXED:
            case PARTIAL:
                return notEmpty(unlocked);
            case AFFORDABLE:
                return notEmpty(affordable);
            case AVAILABLE:
                return notEmpty(available);
            case EXCLUDED:
                return notEmpty(excluded);
            default:
                return notEmpty(locked);
        }
    }

    /** Closed states with no texture of their own are greyed, so they cannot be told apart from the open ones. */
    public boolean isDimmed(GraphNodeState state) {
        switch (state) {
            case LOCKED:
                return locked == null;
            case EXCLUDED:
                return excluded == null;
            default:
                return false;
        }
    }

    private String or(String value, String fallback) {
        return notEmpty(value) ? value : fallback;
    }

    private boolean notEmpty(String value) {
        return value != null && !value.isEmpty();
    }
}
