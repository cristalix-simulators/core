package dev.matswuuu.simulator.quest.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestHudElementTest {

    @Test
    void sameRequirementCount_updatesInPlace() {
        assertFalse(QuestHudElement.needsRebuild(3, 3));
    }

    @Test
    void fewerRequirements_rebuilds() {
        assertTrue(QuestHudElement.needsRebuild(3, 2));
    }

    @Test
    void moreRequirements_rebuilds() {
        assertTrue(QuestHudElement.needsRebuild(3, 4));
    }

    @Test
    void firstRender_rebuilds() {
        // The card has no rows yet, so any positive requirement count differs from zero.
        assertTrue(QuestHudElement.needsRebuild(0, 2));
    }

    @Test
    void emptyRequirements_needNoRebuild() {
        assertFalse(QuestHudElement.needsRebuild(0, 0));
    }
}
