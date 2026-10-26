package dev.matswuuu.simulator.tutorial;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TutorialSequence {

    private final String id;
    private final List<TutorialHint> hints;

    private int currentIndex = -1;
    private long nextClick;
    /**
     * Set while the player replays the guide from the tutorial button: every hint is then
     * dismissed by any click, whatever its {@link TutorialHint#isRequired()} says.
     */
    private boolean replay;

    public TutorialSequence(String id, List<TutorialHint> hints) {
        this.id = id;
        this.hints = hints;
        update();
    }

    public TutorialSequence(String id, TutorialHint... hints) {
        this(id, new ArrayList<>(Arrays.asList(hints)));
    }

    private void update() {
        for (TutorialHint hint : hints) {
            hint.setSequence(this);
            hint.setActive(false);
            hint.remove();
        }
    }

    public void addHint(int index, TutorialHint hint) {
        hints.add(index, hint);
        update();
    }

    public void addHint(TutorialHint... hints) {
        this.hints.addAll(Arrays.asList(hints));
        update();
    }

    public void clearHints() {
        hints.clear();
        update();
    }

    public TutorialHint getCurrent() {
        return currentIndex >= 0 ? hints.get(currentIndex) : null;
    }

    public void next(int index) {
        // Prevent from instant click
        long current = System.currentTimeMillis();
        if (nextClick > current && index != -1) return;
        nextClick = current + 100;

        currentIndex = index;
        update();

        if (currentIndex + 1 >= hints.size()) {
            TutorialService.get().addRead(id);
            return;
        }

        currentIndex++;
        TutorialHint next = hints.get(currentIndex);
        next.setActive(true);
        next.start();
    }

    public void next() {
        next(currentIndex);
    }

    /**
     * Shows the sequence from its first hint, dropping wherever a previous run stopped.
     */
    public void restart() {
        replay = false;
        next(-1);
    }

    /**
     * Shows the sequence from its first hint with every hint treated as optional.
     */
    public void replay() {
        replay = true;
        next(-1);
    }

    /**
     * Whether the shown hint waits for its action instead of being dismissed by any click.
     */
    public boolean isCurrentRequired() {
        TutorialHint current = getCurrent();
        return !replay && current != null && current.isActive() && current.isRequired();
    }

    void complete(TutorialHint hint) {
        if (getCurrent() == hint) {
            next();
        }
    }

    /**
     * Whether a click should be swallowed: a required hint is shown and the cursor is
     * outside the element it highlights.
     */
    public boolean isBlockingClick() {
        return isCurrentRequired() && !getCurrent().isTargetHovered();
    }

}
