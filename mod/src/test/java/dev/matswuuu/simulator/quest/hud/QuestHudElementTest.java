package dev.matswuuu.simulator.quest.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void collapsedCard_showsExpandGlyph() {
        assertEquals("\uE40D", QuestHudElement.stateGlyph(true));
    }

    @Test
    void expandedCard_showsCollapseGlyph() {
        assertEquals("\uE0DB", QuestHudElement.stateGlyph(false));
    }

    // Escapes rather than literal Cyrillic, so the expectation cannot depend on the platform's
    // source encoding. These are QuestHudElement's EXPAND_TOOLTIP and COLLAPSE_TOOLTIP.
    @Test
    void collapsedCard_offersExpandTooltip() {
        assertEquals("\u041F\u043E\u043A\u0430\u0437\u0430\u0442\u044C \u0442\u0440\u0435\u0431\u043E\u0432\u0430\u043D\u0438\u044F",
                QuestHudElement.stateTooltip(true));
    }

    @Test
    void expandedCard_offersCollapseTooltip() {
        assertEquals("\u0421\u043A\u0440\u044B\u0442\u044C \u0442\u0440\u0435\u0431\u043E\u0432\u0430\u043D\u0438\u044F",
                QuestHudElement.stateTooltip(false));
    }
}
