package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObject;
import lombok.Data;

@Data
public abstract class Perk implements GameObject {

    private String name;
    private String displayName;
    private String description;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

}
