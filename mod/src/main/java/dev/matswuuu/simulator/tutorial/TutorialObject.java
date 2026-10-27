package dev.matswuuu.simulator.tutorial;

import dev.matswuuu.simulator.tutorial.hint.TutorialHint;

import java.util.Collection;
import java.util.Optional;

public interface TutorialObject {

    Collection<TutorialSequence> getTutorials();

    default Optional<TutorialSequence> getTutorialSequence(String sequenceId) {
        return getTutorials().stream()
                .filter(sequence -> sequence.getId().equals(sequenceId))
                .findFirst();
    }

    default void onMouseClick() {
        for (TutorialSequence tutorialSequence : getTutorials()) {
            TutorialHint current = tutorialSequence.getCurrent();
            if (current != null
                    && !current.isTargetHovered()
                    && !tutorialSequence.isAwaitingCondition()) {
                tutorialSequence.next();
            }
        }
    }

}
