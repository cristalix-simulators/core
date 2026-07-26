package dev.matswuuu.simulator.tutorial;

import gg.cristalix.enginex.Enginex;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TutorialSequence {

    private final String id;
    private final List<TutorialHintElement> hints;

    private int currentIndex = -1;
    private long nextClick;

    public TutorialSequence(String id, List<TutorialHintElement> hints) {
        this.id = id;
        this.hints = hints;
        update();
    }

    public TutorialSequence(String id, TutorialHintElement... hints) {
        this(id, new ArrayList<>(Arrays.asList(hints)));
    }

    private void update() {
        for (TutorialHintElement hint : hints) {
            hint.setActive(false);
        }
    }

    public void addHint(int index, TutorialHintElement hint) {
        hints.add(index, hint);
        update();
    }

    public void addHint(TutorialHintElement... hints) {
        this.hints.addAll(Arrays.asList(hints));
        update();
    }

    public void clearHints() {
        hints.clear();
        update();
    }

    public TutorialHintElement getCurrent() {
        return currentIndex >= 0 ? hints.get(currentIndex) : null;
    }

    public void next(int index) {
        // Prevent from instant click
        long current = System.currentTimeMillis();
        if (nextClick > current) return;
        nextClick = current + 100;

        currentIndex = index;
        update();
        if (currentIndex + 1 >= hints.size()) {
            TutorialService.get().addRead(id);
            return;
        }

        currentIndex++;
        TutorialHintElement next = hints.get(currentIndex);
        next.setActive(true);
        next.playAppearAnimation();
    }

    public void next() {
        next(currentIndex);
    }

}
