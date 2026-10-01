package dev.matswuuu.simulator.quest.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestHudRequirementElementTest {

    private static final double DELTA = 1e-9;

    @Test
    void halfProgress_isHalf() {
        assertEquals(0.5, QuestHudRequirementElement.fraction(0.5), DELTA);
    }

    @Test
    void zeroProgress_isZero() {
        assertEquals(0.0, QuestHudRequirementElement.fraction(0), DELTA);
    }

    @Test
    void fullProgress_isOne() {
        assertEquals(1.0, QuestHudRequirementElement.fraction(1), DELTA);
    }

    @Test
    void progressAboveOne_clampsToOne() {
        assertEquals(1.0, QuestHudRequirementElement.fraction(1.5), DELTA);
    }

    @Test
    void negativeProgress_clampsToZero() {
        assertEquals(0.0, QuestHudRequirementElement.fraction(-0.5), DELTA);
    }

    @Test
    void notANumber_becomesZero() {
        assertEquals(0.0, QuestHudRequirementElement.fraction(Double.NaN), DELTA);
    }
}
