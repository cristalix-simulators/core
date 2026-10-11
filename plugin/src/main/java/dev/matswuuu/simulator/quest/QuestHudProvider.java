package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the quest HUD snapshot for a player: the quests they hold and have not finished.
 *
 * <p>A view of {@link PlayerQuestStore}, not a recomputation of which quests look available. A quest
 * reaches the HUD by being taken in the menu and leaves it by being finished, and nothing here
 * decides either — {@link QuestService#claim} does.
 *
 * <p>Completion is computed exactly as
 * {@link dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData#isCompleted()} computes it,
 * and that is the rule {@link QuestService#isCompleted} applies server-side, so the HUD row and the
 * quest menu agree about whether a quest is done rather than merely happening to. The agreement
 * covers the empty requirement list as well: the payload reads one as unfinished, because a quest
 * whose requirements could not be resolved is not a finished quest. {@link #isCompleted(List)} below
 * is the one place that still reads such a list as vacuously finished, which is unreachable rather
 * than agreed - see there.
 */
public class QuestHudProvider {

    private final QuestService questService;
    private final RequirementService requirementService;

    public QuestHudProvider(QuestService questService, RequirementService requirementService) {
        this.questService = questService;
        this.requirementService = requirementService;
    }

    /** One quest's position in the config, carried alongside the payload so the sort has a key. */
    private record Held(int order, QuestHudPayload.Quest quest) {
    }

    public QuestHudPayload snapshot(SimulatorPlayer player) {
        Map<String, Integer> order = configOrder();
        PlayerQuestStore store = player.getQuestStore();

        List<Held> held = new ArrayList<>();
        for (QuestData questData : store.getQuests().values()) {
            String questId = questData.getId();
            Integer position = order.get(questId);
            if (position == null) {
                // The quest was deleted from the config after it was taken. Skipped silently on
                // purpose: this runs on the 20-tick HUD poll, so a warning here would repeat once
                // per player per tick. QuestService#normalizeQuests already warned once, at load.
                continue;
            }

            QuestDefinition definition = questService.getQuestDefinition(questId).orElse(null);
            if (definition == null) {
                // This and the order lookup above resolve the same reloadable config, so under a
                // consistent config they fail together; kept separately as defence in depth on a
                // per-tick path. Order is read once before the loop, this per quest, so a swap
                // between them would tear the pair apart - reachable only if the poll or the reload
                // ever leaves the main thread, which neither does today.
                continue;
            }

            List<QuestHudPayload.Requirement> requirements = sortedById(definition.getRequirements())
                    .stream()
                    .map(requirement -> toRow(requirementService.getRequirementData(
                            new QuestRequirementContext(player, questData), requirement)))
                    .toList();

            if (isCompleted(requirements)) {
                continue;
            }

            held.add(new Held(position,
                    new QuestHudPayload.Quest(questId, definition.getDisplayName(), requirements)));
        }

        held.sort(Comparator.comparingInt(Held::order));
        return new QuestHudPayload(held.stream().map(Held::quest).toList());
    }

    /**
     * Each quest's position in the quest config, first declaration winning.
     *
     * <p>The order has to come from here and not from the store: {@code PlayerQuestStore#quests} is a
     * {@code HashMap}, and {@code QuestHudPayload} is compared by value to decide whether to ship
     * {@code sim:update-hud}. Map order would make an unchanged store produce an unequal payload and
     * re-send on every poll.
     *
     * <p>Nothing enforces that a quest id is unique across branches, so the first branch to declare
     * one owns its position — the same {@code (first, _) -> first} collapse
     * {@code QuestMenu.open} applies, so the HUD and the menu cannot disagree about the set.
     */
    private Map<String, Integer> configOrder() {
        Map<String, Integer> order = new HashMap<>();
        for (QuestBranchDefinition branch : questService.getQuestBranches()) {
            for (QuestDefinition definition : branch.getQuests()) {
                order.putIfAbsent(definition.getId(), order.size());
            }
        }
        return order;
    }

    /**
     * A null requirement id sorts last instead of throwing.
     *
     * <p>{@code Requirement#id} carries no {@code @NotBlank} - unlike {@code QuestDefinition#id} - so a
     * config row may legitimately omit it. A plain {@code Comparator.comparing(Requirement::getId)}
     * would throw on such a row, and this runs from the shared 20-tick HUD poll, so the throw would
     * repeat for every online player on every tick instead of failing once at config load.
     *
     * <p>The null ordering has to be attached to the <em>key</em> comparator:
     * {@code Comparator.nullsLast(Comparator.comparing(Requirement::getId))} does not work, because
     * {@code nullsLast} guards the elements it is handed, and here the element - the {@code
     * Requirement} - is non-null while the null lives in the id it extracts. Guarding the elements
     * therefore still reaches {@code String#compareTo(null)} and throws. This form compares the
     * extracted ids and orders a null id last.
     *
     * <p>Sorting such a requirement last rather than filtering it out keeps it on the HUD: the player
     * can still see and work on it, whereas dropping it would silently hide progress they are making.
     */
    private static final Comparator<Requirement> BY_ID_NULLS_LAST =
            Comparator.comparing(Requirement::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    /**
     * Orders requirements so the client can pair them to their rows by index. Sorting by id is what
     * makes that pairing stable: {@code QuestDefinition#getRequirements} is a {@code Set} and
     * {@code docs/architecture.md} forbids depending on its iteration order. Sorting is also stable,
     * so requirements sharing an id keep their relative order.
     */
    static List<Requirement> sortedById(Collection<Requirement> requirements) {
        return requirements.stream()
                .sorted(BY_ID_NULLS_LAST)
                .toList();
    }

    /**
     * Projects the shared {@code RequirementData} onto the wire row.
     *
     * <p>The row carries no {@code BigNumber}. The client only renders this value, so a number on the
     * wire would have it deserialise a {@code BigNumber} on every HUD update to draw text it could
     * have been handed ready-made. That is what the preformatted {@code progressText} is for: the
     * colourised string is built once here rather than per client render.
     *
     * <p>A null or zero {@code required} is read as no progress rather than as an error — see
     * {@link #hasTarget(RequirementData)}.
     */
    static QuestHudPayload.Requirement toRow(RequirementData data) {
        RequirementDescription description = data.getDescription();
        String displayName = description == null ? "" : description.getDisplayName();
        boolean hasTarget = hasTarget(data);
        // With no target, RequirementData#getProgressText would dereference the null on either branch
        // before producing anything, and BigNumber.format already reads a null number as "0" — so "0" is
        // the same text the healthy path yields for a zero target.
        return new QuestHudPayload.Requirement(displayName,
                Math.clamp(hasTarget ? data.getProgress() : 0, 0, 1),
                hasTarget ? data.getProgressText() : "0");
    }

    /**
     * Whether the requirement has a target to measure against.
     *
     * <p>Reached with a null or zero {@code required} only by a handler that <em>overrides</em>
     * {@code RequirementHandler#getProgress}, which can then hand {@link #toRow} a target of its own without
     * ever dividing by it. {@link #snapshot} hands {@code toRow} what {@code RequirementService} built, and for
     * a handler that leaves {@code getProgress} at its default that is the wrong order: {@code getRequirementData}
     * computes the progress — {@code completed.copy().divide(required).toDouble()} — and
     * {@code BigNumber#divide} throws {@code ArithmeticException} on a zero divisor while a null target is
     * dereferenced outright, so the throw happens before this method is ever entered. That upstream throw is
     * contained by {@code HudService#collect}, which drops the whole quest HUD for that player for one tick.
     *
     * <p>The default-handler shapes are reachable from config: {@code BigNumberRequirement#value} carries
     * {@code @NotNull} but no {@code @Positive}, so the loader rejects an absent target and accepts a zero one.
     *
     * <p>Reporting no progress keeps the row on the HUD as work the player can still make, which is the
     * choice this class already makes for a requirement with no id.
     */
    private static boolean hasTarget(RequirementData data) {
        BigNumber required = data.getRequired();
        return required != null && required.toDouble() != 0;
    }

    private static boolean isCompleted(List<QuestHudPayload.Requirement> requirements) {
        // Vacuously true for an empty list, unlike QuestMenuPayload.QuestData#isCompleted(), which
        // reads an empty list as unfinished. That is the one input on which the two views - this row
        // check and the derivation the mod reads off the payload - do not agree, and it cannot reach
        // either of them: QuestDefinition#getRequirements is @NotEmpty, so a resolved quest never
        // yields an empty list, and an unresolvable one never yields a row list at all, because
        // getRequirementData throws on it first and HudService#collect contains that throw. Every
        // quest that does reach either check is therefore read the same way by both.
        return requirements.stream().allMatch(requirement -> requirement.getProgress() >= 1);
    }
}
