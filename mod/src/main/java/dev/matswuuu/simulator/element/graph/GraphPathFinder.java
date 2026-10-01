package dev.matswuuu.simulator.element.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resolves the chain a node would have to go through before it can be taken: the ids from one
 * node back to the first completed quest below it, the node itself included.
 *
 * <p>It works on ids and parent lists alone, with no node elements and no engine types, so a
 * chain can be solved for a graph that is not on screen yet and this class can be tested
 * without a client. A consumer solves the chain for whatever it is pointing at, marks the
 * nodes through {@link GraphNodeElement#setOnPath(boolean)} and paints the links through
 * {@link GraphLink#refresh(GraphStyle, boolean)}.
 *
 * <p>The graph is read as it stands when {@link #recompute()} runs and is neither copied nor
 * validated, so a consumer that swaps its map hands it over first and recomputes after. The
 * completed set is the one exception: it is copied, so a collection the caller goes on
 * mutating cannot change an answer that has already been computed.
 *
 * <p><b>The three rules.</b>
 * <ul>
 * <li><b>Every parent is required.</b> A chain is the union of the chains of <b>all</b> of a
 * node's parents plus the node itself. A quest unlocks when all of its parents are completed,
 * which is the same all-of-them rule the quest menu resolves its node states with, so a chain
 * that reaches one parent and misses another reaches nothing and the node has no chain at
 * all. A node with no parents, or with an empty parent list, is a root and its chain is
 * itself;</li>
 * <li><b>Completed nodes are anchors.</b> A completed quest needs nothing above it, so its
 * chain is itself and nothing relaxes it further: it is where every chain above it ends up.
 * Such a node needs no chain of its own either, which is why {@link #pathTo(String)} answers
 * empty for it;</li>
 * <li><b>Growth is driven by a worklist.</b> Every node is relaxed once, and is then relaxed
 * again only when the chain of something it requires has actually grown. The order the graph
 * hands its nodes out in therefore does not decide the work done: rescanning until nothing
 * changes would, and on a long linear storyline — the shape a single branch has — that is
 * thousands of passes over thousands of nodes, however the ids happen to be ordered. A cycle
 * needs no guard here, since a node is only re-queued by a chain that grew and no chain can
 * grow forever; the second half of the guard is in {@code relax}, a parent whose own chain
 * already contains the node being a circular justification that contributes nothing. That
 * check cannot fire while every parent is required, because a pair that justifies each other
 * never gets a chain to justify with in the first place; it is kept as the donor wrote it
 * rather than dropped as dead code, since it is the same rule that keeps the loop from feeding
 * itself.</li>
 * </ul>
 *
 * <p><b>Not ported</b> from the donor's path finder, because none of it means anything for a
 * quest:
 * <ul>
 * <li>the cost ranking ({@code nextCost}, {@code costs}) and the search for the cheapest way
 * up: a quest has no price to buy, so there is nothing to rank and nothing to choose between
 * two ways through the same branch. The union of all parents is the only answer, which is why
 * a chain here can only grow;</li>
 * <li>{@code TalentParentsMode}: a node requires all of its parents, or it is a root. There is
 * no at-least-N of them, and no any-neighbour either;</li>
 * <li>{@code isBuyable} and the requirement that a chain be connected to the start node:
 * nothing is bought here, and demanding a route to the first node would buy a structure a
 * quest graph has no business having, since a side branch is a valid chain on its own;</li>
 * <li>the adjacency in both directions, and the {@code rebuild} pass that built it: it existed
 * for the connectivity mode above, and the parent direction is all a chain needs.</li>
 * </ul>
 *
 * <p>A node the consumer paints as {@link GraphNodeState#EXCLUDED} still resolves a chain
 * here. Excluding a branch is a look decision the consumer takes on its own side, so whether
 * to draw a chain for such a node is its call as well.
 */
public class GraphPathFinder {

    /** The graph: node id to the ids it requires, {@code null} or empty for a root. */
    private Map<String, ? extends Collection<String>> parents =
            Collections.<String, Collection<String>>emptyMap();

    /** Ids that are already completed, the anchors every chain is justified against. */
    private Set<String> taken = Collections.<String>emptySet();

    /** Chain per id: the ids the node depends on, itself included. No entry means no chain. */
    private final Map<String, Set<String>> paths = new HashMap<>();

    /**
     * @param parents node id to the ids it requires, {@code null} for an empty graph
     */
    public GraphPathFinder setParents(Map<String, ? extends Collection<String>> parents) {
        this.parents = parents == null ? Collections.<String, Collection<String>>emptyMap() : parents;
        return this;
    }

    /**
     * @param taken the completed node ids, which is every node whose
     *              {@link GraphNodeState#isTaken()} holds, so {@code MAXED} and {@code PARTIAL}
     */
    public GraphPathFinder setTaken(Collection<String> taken) {
        this.taken = taken == null ? Collections.<String>emptySet() : new HashSet<>(taken);
        return this;
    }

    /**
     * Solves the chain of every node of the graph, from the graph and the completed set as
     * they stand right now. Call it after either changed; the answer of {@link #pathTo(String)}
     * before the first call is empty for everything.
     */
    public void recompute() {
        paths.clear();

        // Anchors first: a completed quest needs nothing above it, and it is what every chain
        // above it is justified against. Every completed id is seeded, including one the graph
        // does not list: it is completed either way, so a node whose parent list reaches out
        // of the loaded graph is still anchored by it. pathTo answers nothing for such an id,
        // it is only ever looked up as a parent.
        for (String id : taken) {
            if (id == null) {
                continue;
            }
            paths.put(id, Collections.singleton(id));
        }

        if (parents.isEmpty()) {
            return;
        }

        // The reverse edges: what has to be relaxed again when a chain grows. Without them a
        // node can only be revisited by rescanning the whole graph, and rescanning until
        // nothing changes costs a pass per node in the worst case — which is what a graph
        // whose parents are listed after their children, or whose ids happen to hash into
        // child-before-parent order, is: a linear storyline in a HashMap does thousands of
        // passes and freezes the client for seconds. The worklist below visits a node when
        // something it requires has actually grown, so the order the map hands the nodes out
        // in stops mattering.
        Map<String, List<String>> dependents = new HashMap<>();
        for (Map.Entry<String, ? extends Collection<String>> entry : parents.entrySet()) {
            Collection<String> required = entry.getValue();
            if (required == null) {
                continue;
            }
            for (String parentId : required) {
                List<String> list = dependents.get(parentId);
                if (list == null) {
                    list = new ArrayList<>();
                    dependents.put(parentId, list);
                }
                list.add(entry.getKey());
            }
        }

        // Every node once to begin with: a root, and a node whose parents all carry a chain
        // already, both resolve on the first pass without anything having to grow first. A
        // null key is dropped rather than queued, so a malformed id cannot come back out of
        // a chain for the consumer to dereference on the render path — and cannot turn into a
        // throw here either, which is what queueing it would do.
        Deque<String> queue = new ArrayDeque<>();
        Set<String> queued = new HashSet<>();
        for (String id : parents.keySet()) {
            if (id == null) {
                continue;
            }
            queue.add(id);
            queued.add(id);
        }
        while (!queue.isEmpty()) {
            String id = queue.poll();
            queued.remove(id);
            if (!relax(id, parents.get(id))) {
                continue;
            }
            List<String> waiting = dependents.get(id);
            if (waiting == null) {
                continue;
            }
            for (String nodeId : waiting) {
                // The set is what keeps a node from being queued over and over while it is
                // still waiting to come up: a single growth has to relax each dependent once.
                if (queued.add(nodeId)) {
                    queue.add(nodeId);
                }
            }
        }
    }

    /**
     * The chain of one node: itself and every ancestor it depends on, unmodifiable. Empty when
     * there is no chain to draw, which is an id the graph does not know, a completed node, or
     * a node one of whose parents has no chain of its own.
     */
    public Set<String> pathTo(String targetId) {
        if (targetId == null || taken.contains(targetId)) {
            return Collections.emptySet();
        }

        Set<String> path = parents.containsKey(targetId) ? paths.get(targetId) : null;
        return path == null ? Collections.<String>emptySet() : Collections.unmodifiableSet(path);
    }

    /**
     * One relaxation of one node: the union of the chains of all of its parents plus itself,
     * stored only when it says something the stored chain did not.
     *
     * @return {@code true} when the stored chain grew
     */
    private boolean relax(String id, Collection<String> parentIds) {
        // An anchor is already as short as a chain gets, and a completed node needs nothing.
        if (taken.contains(id)) {
            return false;
        }

        Set<String> path = new HashSet<>();
        path.add(id);

        // Absent parents and empty parent lists are the root case: the chain is the node.
        if (parentIds != null && !parentIds.isEmpty()) {
            for (String parentId : parentIds) {
                // Nothing stored means nothing justifies this parent: a quest that is neither
                // in the graph nor done cannot be reached from here.
                Set<String> parentPath = paths.get(parentId);
                if (parentPath == null) {
                    return false;
                }
                // The parent is only reachable through this node, so the pair is circular and
                // no order of taking the two quests ever satisfies it.
                if (parentPath.contains(id)) {
                    return false;
                }
                path.addAll(parentPath);
            }
        }

        // A parent chain only grows, so a later union of this node covers the earlier one.
        // A union that adds nothing is not worth storing, and reporting no change is what
        // lets the pass loop stop.
        Set<String> known = paths.get(id);
        if (known != null && known.containsAll(path)) {
            return false;
        }

        paths.put(id, path);
        return true;
    }

}
