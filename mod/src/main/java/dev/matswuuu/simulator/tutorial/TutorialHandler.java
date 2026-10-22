package dev.matswuuu.simulator.tutorial;

public interface TutorialHandler {

    default String getTutorialId() {
        return "";
    }

    default TutorialSequence getTutorialSequence() {
        return null;
    }

    default void onMouseClick() {
        TutorialSequence tutorialSequence = getTutorialSequence();
        if (tutorialSequence == null) return;

        TutorialHintElement current = tutorialSequence.getCurrent();
        if (current != null && !tutorialSequence.isCurrentRequired()) {
            tutorialSequence.next();
        }
    }

    default boolean isTutorialBlockingClick() {
        TutorialSequence tutorialSequence = getTutorialSequence();
        return tutorialSequence != null && tutorialSequence.isBlockingClick();
    }

    default boolean tryOpenTutorial() {
        String tutorialId = getTutorialId();
        if (tutorialId != null && !tutorialId.isEmpty()) {
            return TutorialService.get().open(tutorialId, false);
        } else {
            return false;
        }
    }

    void init();

}
