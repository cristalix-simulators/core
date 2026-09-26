package dev.matswuuu.simulator.element.graph;

import gg.cristalix.enginex.color.Color;
import lombok.Getter;

/**
 * Link fill colors per node state, extracted from {@code wada-mod.jar} node style.
 * Wada renders each link in two passes: a wider stroke quad strip, then the fill
 * strip ({@code h.c.c}), both as segmented squares so dashes can animate.
 */
@Getter
public class GraphLinkColors {

    private Color lockedFill;
    private Color lockedStroke;

    private Color availableFill;
    private Color availableStroke;

    private Color unlockedFill;
    private Color unlockedStroke;

    private Color excludedFill;
    private Color excludedStroke;

    public GraphLinkColors setLockedFill(Color lockedFill) {
        this.lockedFill = lockedFill;
        return this;
    }

    public GraphLinkColors setLockedStroke(Color lockedStroke) {
        this.lockedStroke = lockedStroke;
        return this;
    }

    public GraphLinkColors setAvailableFill(Color availableFill) {
        this.availableFill = availableFill;
        return this;
    }

    public GraphLinkColors setAvailableStroke(Color availableStroke) {
        this.availableStroke = availableStroke;
        return this;
    }

    public GraphLinkColors setUnlockedFill(Color unlockedFill) {
        this.unlockedFill = unlockedFill;
        return this;
    }

    public GraphLinkColors setUnlockedStroke(Color unlockedStroke) {
        this.unlockedStroke = unlockedStroke;
        return this;
    }

    public GraphLinkColors setExcludedFill(Color excludedFill) {
        this.excludedFill = excludedFill;
        return this;
    }

    public GraphLinkColors setExcludedStroke(Color excludedStroke) {
        this.excludedStroke = excludedStroke;
        return this;
    }

    public Color fillFor(GraphNodeState state, Color fallback) {
        if (state == null) {
            return availableFill != null ? availableFill : fallback;
        }
        switch (state) {
            case LOCKED:
                return lockedFill != null ? lockedFill : fallback;
            case EXCLUDED:
                return excludedFill != null ? excludedFill : fallback;
            case PARTIAL:
            case MAXED:
                return unlockedFill != null ? unlockedFill : fallback;
            case AVAILABLE:
            case AFFORDABLE:
            default:
                return availableFill != null ? availableFill : fallback;
        }
    }

    public Color strokeFor(GraphNodeState state, Color fallback) {
        if (state == null) {
            return availableStroke != null ? availableStroke : fallback;
        }
        switch (state) {
            case LOCKED:
                return lockedStroke != null ? lockedStroke : fallback;
            case EXCLUDED:
                return excludedStroke != null ? excludedStroke : fallback;
            case PARTIAL:
            case MAXED:
                return unlockedStroke != null ? unlockedStroke : fallback;
            case AVAILABLE:
            case AFFORDABLE:
            default:
                return availableStroke != null ? availableStroke : fallback;
        }
    }
}
