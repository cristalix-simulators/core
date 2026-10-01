package dev.matswuuu.simulator.element.graph;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphPathFinderTest {

    /**
     * The graph under test, as alternating id and the parents it requires. The insertion order
     * is the order {@link GraphPathFinder#recompute()} relaxes the nodes in, so a graph written
     * child first is what forces the pass loop to do what it exists for.
     *
     * @param idsAndParents an id followed by what it requires, {@code null} for a root
     */
    private static Map<String, ? extends Collection<String>> graph(Object... idsAndParents) {
        Map<String, List<String>> graph = new LinkedHashMap<>();
        for (int index = 0; index < idsAndParents.length; index += 2) {
            graph.put((String) idsAndParents[index], requires(idsAndParents[index + 1]));
        }
        return graph;
    }

    private static List<String> requires(Object parents) {
        return parents == null ? null : Arrays.asList((String[]) parents);
    }

    private static String[] requiring(String... parentIds) {
        return parentIds;
    }

    private static GraphPathFinder finder(Map<String, ? extends Collection<String>> parents, String... taken) {
        return new GraphPathFinder()
                .setParents(parents)
                .setTaken(Arrays.asList(taken));
    }

    private static Set<String> path(String... ids) {
        return new HashSet<>(Arrays.asList(ids));
    }

    @Test
    void rootWithoutParents_isItsOwnChain() {
        GraphPathFinder finder = finder(graph("root", null));

        finder.recompute();

        assertEquals(path("root"), finder.pathTo("root"));
    }

    @Test
    void chainToTakenRoot_containsEveryAncestor() {
        GraphPathFinder finder = finder(graph(
                "top", requiring("middle"),
                "middle", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();

        assertEquals(path("top", "middle", "root"), finder.pathTo("top"));
        assertEquals(path("middle", "root"), finder.pathTo("middle"));
        // The anchor needs nothing above it, so it is not on a chain of its own.
        assertTrue(finder.pathTo("root").isEmpty());
    }

    @Test
    void chainBottomsOutAtTakenNode_stopsThereAndKeepsTheAnchor() {
        GraphPathFinder finder = finder(graph(
                "top", requiring("taken"),
                "taken", requiring("below"),
                "below", null
        ), "taken");

        finder.recompute();

        // Nothing above the anchor is done, so the walk cannot reach past it: it is the floor
        // the chain ends on rather than a root of its own.
        assertEquals(path("top", "taken"), finder.pathTo("top"));
        assertTrue(finder.pathTo("taken").isEmpty());
        // The node under the anchor is a root in its own right, so it is a chain of its own,
        // it is simply not part of the one above.
        assertEquals(path("below"), finder.pathTo("below"));
    }

    @Test
    void takenTarget_hasNoChain() {
        GraphPathFinder finder = finder(graph(
                "child", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();

        assertTrue(finder.pathTo("root").isEmpty());
        // It is still the anchor of everything above it.
        assertEquals(path("child", "root"), finder.pathTo("child"));
    }

    @Test
    void unknownTarget_hasNoChain() {
        GraphPathFinder finder = finder(graph(
                "child", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();

        assertTrue(finder.pathTo("missing").isEmpty());
        assertTrue(finder.pathTo(null).isEmpty());
    }

    @Test
    void takenParentOutsideTheGraph_stillAnchorsItsChild() {
        // "root" is completed but is not a node of the branch that was handed over, which is
        // how a quest of another branch ends up in a parent list: it is done, so the chain walks
        // down to it, and the walk stops there rather than failing.
        GraphPathFinder finder = finder(graph(
                "top", requiring("root"),
                "middle", requiring("top"),
                "side", null
        ), "root");

        finder.recompute();

        assertEquals(path("middle", "top", "root"), finder.pathTo("middle"));
        // Nothing to ask about an id that is not a node, taken or not.
        assertTrue(finder.pathTo("root").isEmpty());
    }

    @Test
    void multipleParents_chainIsTheUnionOfEveryParentChain() {
        // Two branches meet in one node, and a quest requires all of its parents, so the chain
        // covers both branches rather than the shorter half of the tree.
        GraphPathFinder finder = finder(graph(
                "join", requiring("left", "right"),
                "left", requiring("root"),
                "right", requiring("side"),
                "side", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();

        assertEquals(path("join", "left", "right", "side", "root"), finder.pathTo("join"));
        assertEquals(path("right", "side", "root"), finder.pathTo("right"));
        assertEquals(path("left", "root"), finder.pathTo("left"));
    }

    @Test
    void parentWithoutChain_leavesTheChildWithoutOne() {
        // "left" is justified by the completed root and "gone" is not in the graph at all, so
        // the node that requires both of them has no chain: one parent nothing can justify is
        // enough to rule the whole chain out.
        GraphPathFinder finder = finder(graph(
                "join", requiring("left", "gone"),
                "left", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();

        assertTrue(finder.pathTo("join").isEmpty());
        // The reachable half is untouched: a node needing all of its parents is out of reach,
        // not the branch that happens to end in one that is.
        assertEquals(path("left", "root"), finder.pathTo("left"));
    }

    @Test
    void parentCycle_terminatesAndLeavesTheCycleUnsolved() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            // Two quests requiring each other can never be taken first, so the pass loop has to
            // give up on them rather than feed itself, and the healthy branch beside them has to
            // come out of it untouched.
            GraphPathFinder finder = finder(graph(
                    "ok", requiring("root"),
                    "a", requiring("b"),
                    "b", requiring("a"),
                    "root", null
            ), "root");

            finder.recompute();

            assertEquals(path("ok", "root"), finder.pathTo("ok"));
            // Neither end of the cycle resolves, so no chain ever holds a node that also holds
            // itself.
            assertTrue(finder.pathTo("a").isEmpty());
            assertTrue(finder.pathTo("b").isEmpty());
        });
    }

    @Test
    void nodeReachableOnlyOnALaterPass_stillGetsItsWholeChain() {
        // Written deepest first, so every node of this chain is relaxed before the parent it
        // waits on. Three passes are needed here, and the loop is capped at one per node.
        GraphPathFinder finder = finder(graph(
                "c", requiring("b"),
                "b", requiring("a"),
                "a", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();

        assertEquals(path("c", "b", "a", "root"), finder.pathTo("c"));
        assertEquals(path("b", "a", "root"), finder.pathTo("b"));
        assertEquals(path("a", "root"), finder.pathTo("a"));
    }

    @Test
    void recomputeTwice_givesTheSameAnswer() {
        Map<String, ? extends Collection<String>> parents = graph(
                "join", requiring("left", "right"),
                "left", requiring("root"),
                "right", requiring("root"),
                "root", null
        );
        GraphPathFinder finder = finder(parents, "root");

        finder.recompute();
        Map<String, Set<String>> first = new LinkedHashMap<>();
        for (String id : parents.keySet()) {
            first.put(id, finder.pathTo(id));
        }

        finder.recompute();

        for (Map.Entry<String, Set<String>> entry : first.entrySet()) {
            assertEquals(entry.getValue(), finder.pathTo(entry.getKey()), "chain of " + entry.getKey());
        }
    }

    @Test
    void recomputeAfterAGraphSwap_dropsTheChainsOfTheOldOne() {
        GraphPathFinder finder = finder(graph(
                "top", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();
        assertEquals(path("top", "root"), finder.pathTo("top"));

        finder.setParents(graph("root", null)).recompute();

        assertTrue(finder.pathTo("top").isEmpty());
        assertTrue(finder.pathTo("root").isEmpty());
    }

    @Test
    void chainIsNotMutableByTheCaller() {
        GraphPathFinder finder = finder(graph(
                "top", requiring("root"),
                "root", null
        ), "root");

        finder.recompute();
        Set<String> chain = finder.pathTo("top");

        assertThrows(UnsupportedOperationException.class, () -> chain.add("injected"));
        assertEquals(path("top", "root"), finder.pathTo("top"));
    }

    @Test
    void beforeRecompute_noNodeHasAChain() {
        GraphPathFinder finder = finder(graph(
                "top", requiring("root"),
                "root", null
        ), "root");

        assertTrue(finder.pathTo("top").isEmpty());
    }

    @Test
    void emptyGraph_givesNothingToDraw() {
        GraphPathFinder finder = finder(Collections.<String, Collection<String>>emptyMap());

        finder.recompute();

        assertTrue(finder.pathTo("root").isEmpty());
    }

    @Test
    void nullGraphAndNullCompletedSet_doNotThrow() {
        GraphPathFinder finder = new GraphPathFinder()
                .setParents(null)
                .setTaken(null);

        finder.recompute();

        assertTrue(finder.pathTo("root").isEmpty());
    }

    /**
     * A chain is the same whichever order the map hands its nodes out in. The map the
     * consumer builds is a hash map, so this is not a formality: a linear storyline under one
     * is relaxed child before parent at every level, and a solver that waited by rescanning
     * until nothing changed took thousands of passes over a thousand nodes — seconds of
     * frozen client inside a single frame.
     */
    @Test
    void hashOrder_givesTheSameChainsAsTheOrderTheyWereWrittenIn() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            Map<String, List<String>> written = new LinkedHashMap<>();
            written.put("top", Collections.singletonList("middle"));
            written.put("middle", Collections.singletonList("root"));
            written.put("root", null);
            written.put("side", Collections.singletonList("root"));
            written.put("join", Arrays.asList("top", "side"));

            Map<String, List<String>> hashed = new HashMap<>(written);

            GraphPathFinder inOrder = finder(written, "root");
            GraphPathFinder inHashOrder = finder(hashed, "root");
            inOrder.recompute();
            inHashOrder.recompute();

            for (String id : written.keySet()) {
                assertEquals(inOrder.pathTo(id), inHashOrder.pathTo(id), "chain of " + id);
            }
        });
    }

    /**
     * A long single-branch storyline, which is the shape that made the cost a problem: one
     * chain thousands of nodes long, every node required by exactly one other, handed over in
     * the worst order a hash map can produce.
     *
     * <p>The bound is a timeout because the regression it guards against was purely a cost one
     * — the answers were always right. It is set two orders of magnitude above what the worklist
     * costs for this graph (tens of milliseconds) and well below what rescanning until nothing
     * changes costs (seconds), so it is loose enough not to be a flaky number on a slow machine
     * and tight enough to still catch a solver that waits by rescanning. The order-independence
     * of the answers themselves is pinned by {@link #hashOrder_givesTheSameChainsAsTheOrderTheyWereWrittenIn()},
     * which needs no clock at all.
     */
    @Test
    void longLinearStoryline_solvesWithoutWaitingOnTheOrderOfTheGraph() {
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            int depth = 2000;
            Map<String, List<String>> parents = new HashMap<>();
            for (int index = 0; index < depth; index++) {
                parents.put("quest-" + index, index == 0
                        ? Collections.<String>emptyList()
                        : Collections.singletonList("quest-" + (index - 1)));
            }

            GraphPathFinder finder = finder(parents, "quest-0");
            finder.recompute();

            Set<String> chain = finder.pathTo("quest-" + (depth - 1));
            assertEquals(depth, chain.size());
            assertTrue(chain.contains("quest-0"));
            assertTrue(chain.contains("quest-" + (depth - 1)));
        });
    }

    /** The completed set is copied, so a collection the caller keeps editing cannot move an answer. */
    @Test
    void mutatingTheCompletedSetAfterHandingItOver_changesNothing() {
        List<String> taken = new ArrayList<>(Collections.singletonList("root"));
        GraphPathFinder finder = new GraphPathFinder()
                .setParents(graph("top", requiring("root"), "root", null))
                .setTaken(taken);

        taken.add("root");
        finder.recompute();

        // Were the caller's list the one being read, the second "root" would be a second
        // anchor and the top node's chain would be a different set.
        assertEquals(path("top", "root"), finder.pathTo("top"));
    }

    /** A node that stops being completed stops anchoring: it answers for itself instead. */
    @Test
    void anAnchorThatStopsBeingOne_becomesAChainOfItsOwn() {
        Map<String, ? extends Collection<String>> parents = graph(
                "top", requiring("root"),
                "root", null
        );
        GraphPathFinder finder = finder(parents, "root");
        finder.recompute();
        // A completed node needs nothing above it, so there is nothing to draw for it.
        assertTrue(finder.pathTo("root").isEmpty());
        assertEquals(path("top", "root"), finder.pathTo("top"));

        finder.setTaken(Collections.<String>emptyList()).recompute();

        // A chain ends at a completed node or at a root, and this one is a root either way.
        // What changes is that it is now something to draw rather than something already done.
        assertEquals(path("root"), finder.pathTo("root"));
        assertEquals(path("top", "root"), finder.pathTo("top"));
    }

    /**
     * A null in the completed set is skipped rather than seeded as an anchor. Seeding it
     * would hand back a chain holding a null id, and the consumer of a chain looks every id
     * up on the render path — a null there is a null dereference inside a frame.
     */
    @Test
    void nullInTheCompletedSet_isSkippedRatherThanSeededAsAnAnchor() {
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("kid", Collections.<String>singletonList(null));

        GraphPathFinder finder = new GraphPathFinder()
                .setParents(parents)
                .setTaken(Collections.<String>singletonList(null));
        finder.recompute();

        // Were the null seeded, it would be an anchor and "kid" would reach it.
        assertTrue(finder.pathTo("kid").isEmpty());
    }

    /**
     * A null <b>key</b> is dropped rather than queued. It has to be: the worklist below is a
     * deque, which refuses a null element, so queueing it would throw out of
     * {@code recompute} — on the frame the consumer solves its chains in — instead of merely
     * being ignored.
     */
    @Test
    void nullKeyInTheGraph_isDroppedRatherThanQueued() {
        Map<String, List<String>> parents = new HashMap<>();
        parents.put(null, Collections.<String>emptyList());
        parents.put("root", Collections.<String>singletonList(null));
        parents.put("kid", Collections.<String>singletonList("root"));

        GraphPathFinder finder = new GraphPathFinder()
                .setParents(parents)
                .setTaken(Collections.<String>emptyList());

        finder.recompute();

        // The null is what "root" requires, and a dropped key is not something a node can be
        // justified by, so nothing above it resolves either.
        assertTrue(finder.pathTo("root").isEmpty());
        assertTrue(finder.pathTo("kid").isEmpty());
    }

}
