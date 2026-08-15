package dev.matswuuu.simulator.quest.requirement;

import lombok.*;

@Data
public abstract class QuestRequirement {

    private String id;

    public abstract boolean isCompleted();

}
