package dev.matswuuu.simulator.tutorial;

import dev.matswuuu.simulator.tutorial.hint.TutorialHint;
import dev.matswuuu.simulator.util.CooldownUtils;
import gg.cristalix.enginex.Enginex;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class TutorialSequence {

    @Getter
    private final String id;
    private final List<TutorialHint> hints;

    private int currentIndex = -1;
    private boolean replay;

    public TutorialSequence(String id, List<TutorialHint> hints) {
        this.id = id;
        this.hints = hints;
        hideAll();
    }

    public TutorialSequence(String id, TutorialHint... hints) {
        this(id, new ArrayList<>(Arrays.asList(hints)));
    }

    public void hideAll() {
        for (TutorialHint hint : hints) {
            hint.setActive(false);
            hint.remove();
        }
    }

    public void addHint(int index, TutorialHint hint) {
        hints.add(index, hint);
        hideAll();
    }

    public void addHint(TutorialHint... hints) {
        this.hints.addAll(Arrays.asList(hints));
        hideAll();
    }

    public Optional<TutorialHint> getHint(String hintKey) {
        return hints.stream()
                .filter(hint -> hint.getKey().equals(hintKey))
                .findFirst();
    }

    public void clearHints() {
        hints.clear();
        hideAll();
    }

    public TutorialHint getCurrent() {
        return currentIndex >= 0 ? hints.get(currentIndex) : null;
    }

    public void next(int index) {
        CooldownUtils.execute("tutorial-sequence-" + id, () -> {
            currentIndex = index;
            hideAll();

            if (currentIndex + 1 >= hints.size()) {
                TutorialService.get().addRead(id);
                return;
            }

            currentIndex++;
            TutorialHint next = hints.get(currentIndex);
            next.setActive(true);
            next.start();
        }, 100);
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

    public void start(String hintKey) {
        replay = false;
        getHint(hintKey).ifPresent(hint -> next(hints.indexOf(hint)));
    }

    /**
     * Whether the shown hint waits for its action instead of being dismissed by any click.
     */
    public boolean isAwaitingCondition() {
        TutorialHint current = getCurrent();
        return !replay
                && current != null
                && current.isActive()
                && !current.isConditionMet();
    }

}
