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
    private boolean single;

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

    /**
     * Hides the shown hint and drops the progress, so the sequence does not resume on the next click.
     */
    public void stop() {
        hideAll();
        single = false;
        currentIndex = -1;
    }

    public void next(int index) {
        hideAll();

        if (single || isHintsHidden()) {
            single = false;
            currentIndex = -1;
            return;
        }

        currentIndex = index;
        int nextIndex = nextAvailableIndex(index);
        if (nextIndex < 0) {
            TutorialService.get().addRead(id);
            return;
        }

        CooldownUtils.execute("tutorial-sequence-" + id, () -> {
            if (isHintsHidden()) {
                currentIndex = -1;
                return;
            }

            currentIndex = nextIndex;
            activate(hints.get(nextIndex));
        }, 100);
    }

    private int nextAvailableIndex(int index) {
        for (int i = index + 1; i < hints.size(); i++) {
            if (hints.get(i).isAvailable()) {
                return i;
            }
        }
        return -1;
    }

    public void next() {
        next(currentIndex);
    }

    /**
     * Shows the sequence from its first hint, dropping wherever a previous run stopped.
     */
    public void restart() {
        replay = false;
        single = false;
        next(-1);
    }

    /**
     * Shows the sequence from its first hint with every hint treated as optional.
     */
    public void replay() {
        replay = true;
        single = false;
        next(-1);
    }

    public void start(String hintKey) {
        replay = false;
        single = false;
        getHint(hintKey).ifPresent(hint -> next(hints.indexOf(hint)));
    }

    /**
     * Shows only the hint with {@code hintKey}; dismissing it hides the sequence instead of
     * advancing to the following hint, and the sequence is not marked as read.
     */
    public void show(String hintKey) {
        if (isHintsHidden()) return;

        getHint(hintKey).filter(TutorialHint::isAvailable).ifPresent(hint -> {
            hideAll();
            replay = false;
            single = true;
            currentIndex = hints.indexOf(hint);
            activate(hint);
        });
    }

    private void activate(TutorialHint hint) {
        TutorialService.get().trackSequence(this);
        hint.setActive(true);
        hint.start();
    }

    private static boolean isHintsHidden() {
        TutorialService service = TutorialService.get();
        return service != null && service.isHintsHidden();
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
