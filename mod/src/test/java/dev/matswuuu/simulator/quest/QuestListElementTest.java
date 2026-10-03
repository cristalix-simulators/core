package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.graph.GraphNodeState;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.requirement.RequirementData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /**
     * A quest as the payload carries it. Completion is not a field: it is derived from the
     * requirement rows, so a "completed" quest here is one carrying a row that is already full.
     *
     * <p>The row is always there, never an empty list for the unfinished case: {@code isCompleted}
     * is vacuously true on an empty list, so a quest with no rows at all would read as finished and
     * these cases would all be measuring MAXED.
     */
    private static QuestData quest(String id, boolean accepted, boolean completed, String... parents) {
        RequirementData requirement = new RequirementData();
        requirement.setProgress(completed ? 1.0 : 0.0);
        QuestData quest = new QuestData();
        quest.setId(id);
        quest.setDisplayName(id);
        quest.setAccepted(accepted);
        quest.setRequirements(Collections.singletonList(requirement));
        quest.setParents(Arrays.asList(parents));
        return quest;
    }

    /** Keyed by id, the way a branch carries its quests, and in the order the quests are given. */
    private static Map<String, QuestData> quests(QuestData... values) {
        Map<String, QuestData> map = new LinkedHashMap<>();
        for (QuestData quest : values) {
            map.put(quest.getId(), quest);
        }
        return map;
    }

    @Test
    void resolveStates_aFinishedQuestIsMaxed() {
        Map<String, GraphNodeState> states =
                QuestMenu.resolveStates(quests(quest("a", true, true)));

        assertEquals(GraphNodeState.MAXED, states.get("a"),
                "a quest with every requirement met is finished");
    }

    @Test
    void resolveStates_anAcceptedUnfinishedQuestIsPartial() {
        Map<String, GraphNodeState> states =
                QuestMenu.resolveStates(quests(quest("a", true, false)));

        assertEquals(GraphNodeState.PARTIAL, states.get("a"),
                "an accepted quest the player is still working on is partial, not available");
    }

    /** An accepted quest that is also finished reads as finished, not as still in progress. */
    @Test
    void resolveStates_completionIsCheckedBeforeAcceptance() {
        Map<String, GraphNodeState> states =
                QuestMenu.resolveStates(quests(quest("a", true, true)));

        assertEquals(GraphNodeState.MAXED, states.get("a"),
                "an accepted quest that is also finished is finished");
    }

    @Test
    void resolveStates_anUnacceptedQuestWithFinishedParentsIsAvailable() {
        Map<String, GraphNodeState> states = QuestMenu.resolveStates(quests(
                quest("parent", true, true),
                quest("child", false, false, "parent")
        ));

        assertEquals(GraphNodeState.AVAILABLE, states.get("child"),
                "a quest whose parents are all finished is available to take");
    }

    @Test
    void resolveStates_anUnacceptedQuestWithUnfinishedParentsIsLocked() {
        Map<String, GraphNodeState> states = QuestMenu.resolveStates(quests(
                quest("parent", true, false),
                quest("child", false, false, "parent")
        ));

        assertEquals(GraphNodeState.LOCKED, states.get("child"),
                "a quest whose parent is not finished is locked");
    }

    /**
     * A parent the player does not hold unlocks nothing, however much of it the player already
     * meets: {@code isCompleted} reads live player state, so a met-but-untaken parent looks
     * finished on its own. {@code QuestService#areParentsCompleted} looks the parent up in the
     * store and treats a miss as unsatisfied, so accepting the child here would offer a click the
     * server answers with PARENT_INCOMPLETE.
     */
    @Test
    void resolveStates_aParentThePlayerDoesNotHoldDoesNotUnlockItsChild() {
        Map<String, GraphNodeState> states = QuestMenu.resolveStates(quests(
                quest("parent", false, true),
                quest("child", false, false, "parent")
        ));

        assertEquals(GraphNodeState.LOCKED, states.get("child"),
                "a parent the player has not taken must not unlock its child");
    }

    /** A parent id that is not a quest of this branch must read as unfinished, never as satisfied. */
    @Test
    void resolveStates_aDanglingParentIdLocksTheQuest() {
        Map<String, GraphNodeState> states = QuestMenu.resolveStates(quests(
                quest("child", false, false, "not-in-this-branch")
        ));

        assertEquals(GraphNodeState.LOCKED, states.get("child"),
                "a parent id that resolves to nothing must not unlock anything");
    }

    @Test
    void resolveStates_isPartialTaken_soTheChainAnchorsOnIt() {
        Map<String, GraphNodeState> states =
                QuestMenu.resolveStates(quests(quest("a", true, false)));

        assertTrue(states.get("a").isTaken(),
                "PARTIAL must count as taken so the path chain anchors on a half-done quest");
    }

    /**
     * isCompleted reads live player state for the requirement types that derive their target that
     * way, so a quest the player has never taken can read as finished the moment the player meets
     * its target. Maxing such a quest offers no click — the click is gated on AVAILABLE — and
     * the server has no completion gate, so the quest would be claimable if it could be clicked.
     * Acceptance is therefore checked before completion, not after.
     */
    @Test
    void resolveStates_anUnacceptedQuestWhoseRequirementsAreMetIsStillAvailable() {
        Map<String, GraphNodeState> states = QuestMenu.resolveStates(quests(
                quest("parent", true, true),
                quest("child", false, true, "parent")
        ));

        assertEquals(GraphNodeState.AVAILABLE, states.get("child"),
                "a quest the player has not taken is available on its parents, however much of it "
                        + "they already meet, or it could never be claimed");
    }

    /**
     * {@code QuestDefinition#parents} carries no constraint, only an emptyList default, so a config
     * that sets the key with nothing under it sends a null — which the client decodes as null again.
     * Absent means no parents, the reading {@code QuestService#areParentsCompleted} already chose.
     */
    @Test
    void resolveStates_absentParentsResolvesAsNoParents() {
        QuestData quest = quest("a", false, false);
        quest.setParents(null);

        Map<String, GraphNodeState> states = QuestMenu.resolveStates(quests(quest));

        assertEquals(GraphNodeState.AVAILABLE, states.get("a"),
                "a quest carrying no parents has nothing blocking it, so it must not throw");
    }
}
