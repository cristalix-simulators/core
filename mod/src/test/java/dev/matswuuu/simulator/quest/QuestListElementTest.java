package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestListElementTest {

    /** Available, so that every test below exercises the id matching rather than the locked branch gate. */
    private static QuestBranch branch(String id, String displayName) {
        return new QuestBranch(id, displayName, Collections.emptyMap(), true);
    }

    /**
     * Ids and display names are the same strings here, so every test below exercises the
     * matching itself rather than the collision the two fields would otherwise create.
     */
    private static List<QuestBranch> branches(String... ids) {
        List<QuestBranch> branches = new ArrayList<>();
        for (String id : ids) {
            branches.add(branch(id, id));
        }
        return branches;
    }

    @Test
    void noBranches_nothingToOpen() {
        assertEquals(-1, QuestListElement.initialBranchIndex(Collections.emptyList(), null));
        assertEquals(-1, QuestListElement.initialBranchIndex(Collections.emptyList(), "main"));
    }

    @Test
    void nullId_opensFirstBranch() {
        List<QuestBranch> branches = branches("main", "side", "daily");
        assertEquals(0, QuestListElement.initialBranchIndex(branches, null));
    }

    @Test
    void matchingId_opensThatBranch() {
        List<QuestBranch> branches = branches("main", "side", "daily");
        assertEquals(1, QuestListElement.initialBranchIndex(branches, "side"));
        assertEquals(2, QuestListElement.initialBranchIndex(branches, "daily"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "main"));
    }

    @Test
    void unknownId_fallsBackToFirstBranch() {
        List<QuestBranch> branches = branches("main", "side");
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "hidden"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, ""));
    }

    @Test
    void nullIdOnBranch_isSkippedWithoutThrowing() {
        // The lookup goes through the argument, so a null id on a branch is skipped rather than
        // dereferenced: an id matching nothing falls back to the first branch, a real one still matches.
        List<QuestBranch> branches = new ArrayList<>(Arrays.asList(
                branch(null, "Main"), branch("side", "Side")
        ));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "missing"));
        assertEquals(1, QuestListElement.initialBranchIndex(branches, "side"));
    }

    @Test
    void duplicateIds_lowestMatchWins() {
        List<QuestBranch> branches = new ArrayList<>(Arrays.asList(
                branch("main", "Main"), branch("side", "Side"), branch("side", "Side"), branch("daily", "Daily")
        ));
        assertEquals(1, QuestListElement.initialBranchIndex(branches, "side"));
    }

    @Test
    void matchingIsExact_notCaseFoldedTrimmedOrPartial() {
        List<QuestBranch> branches = branches("main-story", "side");
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "Main-Story"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "SIDE"));
        assertEquals(1, QuestListElement.initialBranchIndex(branches, "side"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, " main-story"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "main-story "));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "main"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "story"));
    }

    @Test
    void displayNamesAreNotUsedForMatching() {
        List<QuestBranch> branches = new ArrayList<>(Arrays.asList(
                branch("location-0", "Side"), branch("location-1", "Daily")
        ));
        assertEquals(1, QuestListElement.initialBranchIndex(branches, "location-1"));
        // "Daily" is the display name of the second branch, not its id, so nothing matches.
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "Daily"));
        assertEquals(0, QuestListElement.initialBranchIndex(branches, "Side"));
    }
}
