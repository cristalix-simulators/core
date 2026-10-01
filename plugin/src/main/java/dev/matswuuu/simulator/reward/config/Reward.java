package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public abstract class Reward {

    private String id;
    private Display display;

    public abstract boolean isAncestorTo(Reward reward);

    /**
     * @return true if this reward is applied once, only when it is given.
     * False if it must be re-applied every time the player joins.
     */
    public abstract boolean isOneTime();

}
