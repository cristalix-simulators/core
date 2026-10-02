# Quest HUD Port Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Port beeswarm's quest HUD into simulator-core as a working, server-driven top-right quest tracker.

**Architecture:** Reuse the existing generic HUD registry rather than inventing a channel. The server registers a `quest-hud` data provider on `plugin`'s `HudService` (already polled every 20 ticks and diffed); the client registers a matching updater on `mod`'s `HudService` that drives the HUD half of the `QuestMenuManager` bean. The three element classes copied from beeswarm are adapted to simulator-core's DTOs, Java 8, and no-i18n conventions.

**Tech Stack:** Java 8 (`commons`, `mod`), Java 25 (`plugin`), Gradle 9.5.0, Lombok 1.18.48, Gson, EngineX 5.17.6, JUnit 5.10.2, Wada/Bukkit on the server.

**Spec:** `docs/superpowers/specs/2026-10-02-quest-hud-port-design.md` — read it alongside this plan. It carries the rationale, the full adaptation table, and the known-limitation analysis that this plan implements.

## Global Constraints

- `:commons` and `:mod` are **Java 8**. No `var`, no records, no switch expressions, no `List.of`. Use `lombok.val` / `lombok.var`. `:plugin` is Java 25 and may use modern syntax freely.
- `:commons` must stay free of Bukkit, Core API, EngineX, Wada, and persistence. Payload DTOs are Java 8 + Gson + Lombok only.
- No `plugin -> mod` and no `mod -> plugin` dependency. `:plugin` may reference `:commons`; `:mod` may reference `:commons` and `:mod-core`.
- Naming per AGENTS.md: `*Payload` for message DTOs, `*Service` for services, `*Hud` / `*Element` for client UI, `*Provider` for data providers, `*Listener` for listeners.
- Lombok `@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)` is the established idiom in `:mod` and `:commons` for immutable fields.
- No logger in `:mod` client code. The repo's `:mod` does not log; `:plugin` uses `@Slf4j` with the format `message. arg={}`.
- Do not add a mocking framework. Both `:mod` and `:plugin` use plain JUnit 5. EngineX elements need a live render context, so all tested logic must be pure and static.
- Pure logic is extracted into package-private statics purely so it is testable — the established pattern is `QuestListElement.initialBranchIndex`.
- Ordering is load-bearing: `docs/architecture.md` forbids depending on the iteration order of an unordered collection. Where a config collection is a `Set`, sort explicitly.
- Do not touch unrelated in-progress work in the working tree (`plugin/.../logging/*`, `mod/.../quest/QuestInfoModal.java`, `wada-mod.jar`, `talent.zip`).
- Verify with `./gradlew :commons:compileJava :mod:compileJava :plugin:compileJava` and `./gradlew :commons:test :mod:test :plugin:test`. Add `--offline` if the private `repo.c7x.dev` repositories are unreachable; all needed artifacts are already in the local Gradle cache.
- `:mod`, `:commons`, and `:plugin` are **not** covered by `.gitlab-ci.yml`. Nothing upstream catches a break here; run the commands above yourself.

## Baseline

`:mod:compileJava` **currently fails** with 30 errors, all rooted in the unresolved `dev.matswuuu.beeswarm` package. Task 5 onward depend on the copied files; a green `:mod:compileJava` is the primary gate that this port is complete.

---

## File Structure

**Created:**

| Path | Responsibility |
|---|---|
| `commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestHudPayload.java` | Wire DTO: flat list of `{id, displayName, requirements}`. Also holds `KEY`, the shared registry key. |
| `commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestHudPayloadTest.java` | Gson round-trip of the wire format. |
| `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java` | Builds the per-player HUD snapshot; holds the pure `select` used by tests. |
| `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java` | Visible-quest selection rules. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudState.java` | Client-local pin/collapse sets, load/save against `Mod.getData()`. |
| `mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudStateTest.java` | Pin/collapse resolution and persistence round-trip. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java` | `Bean`-less root layout; `apply(payload, state)` reconciles the rendered cards. |

**Modified:**

| Path | Change |
|---|---|
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElement.java` | Full rewrite from the beeswarm copy. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudElement.java` | Full rewrite from the beeswarm copy. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java` | Full rewrite from the beeswarm copy (`QuestHudLayout`), plus `apply` and notification suppression. |
| `mod/src/main/java/dev/matswuuu/simulator/notification/NotificationService.java` | Add `addVisibilityListener`, fire only on change. |
| `mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java` | No change: `QuestMenuManager` is already registered and now carries the HUD. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java` | Fold in the HUD: payload handling, callbacks, notification arbitration, lifecycle. Delete four dead privates; revert `Overlay.add(questMenu)`. |
| `plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java` | Construct `QuestHudProvider`, register the data provider. |

---

### Task 1: `QuestHudPayload` wire DTO

> **COMPLETE** — commits `fa9868d` + `b50aed4`. The Steps below are the original brief and are kept
> for the record; they predate a review finding that changed the row shape (see the Interfaces block
> above for the as-built `Requirement(displayName, progress, progressText)`). As built, the test class
> holds 5 tests: `roundTrip_preservesQuestsAndRequirements`, `emptyPayload_decodesToEmptyList`,
> `key_hasStableValue`, `serializedShape_carriesTheThreeRequirementFieldsAndNoBigNumber`,
> `partialJson_decodesWithDefaultsRatherThanFailing`. Two files also changed beyond this task's
> original scope: `commons/build.gradle.kts` gained a test-scoped Gson dependency (the module had
> none, and the round-trip test needs one) and its javadoc uses `{@code}` rather than `{@link}` for
> `UpdateHudPayload`, which lives only in `:plugin`/`:mod` and cannot resolve from `:commons`.

**Files:**
- Create: `commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestHudPayload.java`
- Create: `commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestHudPayloadTest.java`

**Interfaces:**
- Produces:
  - `public static final String QuestHudPayload.KEY` — the literal `"quest-hud"`. It is a field name
    inside the `sim:update-hud` payload's `data` map, **not** a message channel, so it deliberately
    carries no `sim:` prefix even though every sibling payload constant does.
  - `QuestHudPayload(List<Quest> quests)` and `QuestHudPayload()`.
  - `QuestHudPayload.Quest(String id, String displayName, List<Requirement> requirements)` and no-arg ctor.
  - `QuestHudPayload.Requirement(String displayName, double progress, String progressText)` and no-arg ctor.
  - The nested type is named `Quest` because `dev.matswuuu.simulator.quest.QuestData` already exists in
    `plugin` and is a different thing; the nested name keeps the two from colliding at the call site.

**The row deliberately carries no `BigNumber`.** `BigNumber` declares only `equals(BigNumber)` and
`equals(double)` — both overloads, with no `equals(Object)` and no `hashCode()` — so it has identity
equality. A payload containing one would never compare equal to the previous snapshot, and the
server's `record Cache(Map<String,Object>).equals` gate would report "changed" every poll, shipping
`sim:update-hud` 20 times a second to every player. The wire therefore carries `displayName`,
`progress`, and the preformatted `progressText`; `RequirementData` stays untouched for the quest menu.
This is why `Task 2` calls `RequirementService.getRequirementData` and then projects the result.

- [ ] **Step 1: Write the failing round-trip test**

```java
package dev.matswuuu.simulator.quest.payload;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class QuestHudPayloadTest {

    private static final Gson GSON = new GsonBuilder().create();

    private static RequirementData requirement(String displayName, double required, double completed) {
        RequirementDescription description = new RequirementDescription();
        description.setDisplayName(displayName);
        RequirementData data = new RequirementData();
        data.setDescription(description);
        data.setRequired(new BigNumber(required));
        data.setCompleted(new BigNumber(completed));
        data.setProgress(completed / required);
        return data;
    }

    @Test
    void roundTrip_preservesQuestsAndRequirements() {
        QuestHudPayload payload = new QuestHudPayload(Collections.singletonList(
                new QuestHudPayload.Quest("honey-1", "Собрать мёд",
                        Arrays.asList(requirement("Мёд", 2000, 500)))
        ));

        QuestHudPayload decoded = GSON.fromJson(GSON.toJson(payload), QuestHudPayload.class);

        assertEquals(1, decoded.getQuests().size());
        QuestHudPayload.Quest quest = decoded.getQuests().get(0);
        assertEquals("honey-1", quest.getId());
        assertEquals("Собрать мёд", quest.getDisplayName());
        assertEquals(1, quest.getRequirements().size());

        RequirementData decodedRequirement = quest.getRequirements().get(0);
        assertNotNull(decodedRequirement.getDescription());
        assertEquals("Мёд", decodedRequirement.getDescription().getDisplayName());
        assertEquals(2000, decodedRequirement.getRequired().toDouble());
        assertEquals(500, decodedRequirement.getCompleted().toDouble());
    }

    @Test
    void emptyPayload_decodesToEmptyList() {
        QuestHudPayload decoded = GSON.fromJson(GSON.toJson(new QuestHudPayload()), QuestHudPayload.class);

        assertNotNull(decoded.getQuests());
        assertEquals(0, decoded.getQuests().size());
    }

    @Test
    void key_isStableAcrossTheWire() {
        assertEquals("quest-hud", QuestHudPayload.KEY);
    }
}
```

`Arrays.asList` rather than `List.of`: `:commons` is Java 8 and `List.of` is Java 9+.

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :commons:test --tests "*QuestHudPayloadTest*" --offline`
Expected: FAIL — compilation error, `cannot find symbol: class QuestHudPayload`.

- [ ] **Step 3: Write the DTO**

```java
package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.requirement.RequirementData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * The quests a player can currently work on, as the quest HUD renders them.
 *
 * <p>Flatter than {@link QuestMenuPayload}: the HUD needs no rewards, parents, or node settings.
 * Requirement order is stable because the server sorts by requirement id before emitting — see
 * {@code QuestHudProvider}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestHudPayload {

    /**
     * Field name inside {@code UpdateHudPayload}'s {@code data} map, not a message channel, so it
     * deliberately has no {@code sim:} prefix unlike its sibling payload constants. Server and client
     * must both use this constant.
     */
    public static final String KEY = "quest-hud";

    private List<Quest> quests = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quest {

        private String id;
        private String displayName;
        private List<Requirement> requirements = new ArrayList<>();
    }

    /**
     * Gson builds this through its no-arg constructor and only overwrites fields present in the
     * JSON, so a partial or older payload decodes with defaults instead of failing. The provider must
     * always emit all three keys.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Requirement {

        private String displayName;

        /** Completion fraction, 0-1. */
        private double progress;

        private String progressText;
    }

}
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :commons:test --tests "*QuestHudPayloadTest*" --offline`
Expected: PASS, 3 tests.

- [ ] **Step 5: Commit**

```bash
git add commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestHudPayload.java \
        commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestHudPayloadTest.java
git commit -m "feat(quest): add the quest HUD wire payload"
```

---

### Task 2: Server-side visible-quest selection

**Files:**
- Create: `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java`
- Create: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java`

**Interfaces:**
- Consumes: `QuestHudPayload`, `QuestHudPayload.Quest`, `QuestHudPayload.Requirement` (Task 1); `QuestService.getQuestBranches()`; `RequirementService.getRequirementData(context, requirement)`; `QuestRequirementContext(SimulatorPlayer, QuestData)`; `SimulatorPlayer.getQuestStore()`; the domain type `dev.matswuuu.simulator.requirement.config.Requirement`.
- Produces:
  - `public QuestHudProvider(QuestService questService, RequirementService requirementService)`
  - `public QuestHudPayload snapshot(SimulatorPlayer player)`
  - `static List<QuestHudPayload.Quest> select(Map<String, List<QuestHudPayload.Requirement>> requirementsByQuest, Map<String, String> displayNamesByQuest, Map<String, List<String>> parentsByQuest, List<String> configOrder)` — package-private, for tests.
  - `static List<Requirement> sortedById(Collection<Requirement> requirements)` — package-private, for tests.
- **Name collision**: `QuestHudPayload.Requirement` (the wire row) and
  `dev.matswuuu.simulator.requirement.config.Requirement` (the config type) share a simple name. Import
  the config type — it is the one named in the comparator and the stream lambda — and spell the wire row
  `QuestHudPayload.Requirement` everywhere it must be named.

- [ ] **Step 1: Write the failing selection tests**

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.ResourceRequirement;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static java.util.Collections.emptyList;

class QuestHudProviderTest {

    private static QuestHudPayload.Requirement at(double progress) {
        return new QuestHudPayload.Requirement("req", progress, "0 / 10");
    }

    private static List<String> ids(List<QuestHudPayload.Quest> quests) {
        return quests.stream().map(QuestHudPayload.Quest::getId).toList();
    }

    @Test
    void noParents_notComplete_isSelected() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.5)));
        Map<String, String> names = Map.of("a", "A");
        Map<String, List<String>> parents = Map.of("a", emptyList());

        List<QuestHudPayload.Quest> selected =
                QuestHudProvider.select(reqs, names, parents, List.of("a"));

        assertEquals(List.of("a"), ids(selected));
    }

    @Test
    void allRequirementsComplete_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void progressExactlyOne_isComplete() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void emptyRequirementList_isCompleteAndExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", emptyList());
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void incompleteParent_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("parent", List.of(at(0.5)));
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("parent", emptyList());
        parents.put("child", List.of("parent"));

        assertEquals(List.of("parent"), ids(QuestHudProvider.select(
                reqs, Map.of("parent", "P", "child", "C"), parents, List.of("parent", "child"))));
    }

    @Test
    void multipleParents_allMustBeComplete() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        reqs.put("b", List.of(at(0.5)));
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("a", emptyList());
        parents.put("b", emptyList());
        parents.put("child", Arrays.asList("a", "b"));

        List<String> selected = ids(QuestHudProvider.select(
                reqs, Map.of("a", "A", "b", "B", "child", "C"), parents, List.of("a", "b", "child")));

        assertEquals(List.of("b"), selected);
    }

    @Test
    void danglingParent_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = Map.of("child", List.of("does-not-exist"));

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("child", "C"), parents, List.of("child"))));
    }

    @Test
    void nullParents_isExcluded() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("child", List.of(at(0.0)));

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("child", "C"), new HashMap<>(), List.of("child"))));
    }

    @Test
    void configOrderIsPreserved() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("z", List.of(at(0.1)));
        reqs.put("a", List.of(at(0.1)));
        reqs.put("m", List.of(at(0.1)));
        Map<String, List<String>> parents = new HashMap<>();
        parents.put("z", emptyList());
        parents.put("a", emptyList());
        parents.put("m", emptyList());

        List<String> selected = ids(QuestHudProvider.select(
                reqs, Map.of("z", "Z", "a", "A", "m", "M"), parents, List.of("z", "a", "m")));

        assertEquals(List.of("z", "a", "m"), selected);
    }

    @Test
    void selectionCarriesDisplayNameAndRequirements() {
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.25)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        QuestHudPayload.Quest quest = QuestHudProvider.select(
                reqs, Map.of("a", "Collect honey"), parents, List.of("a")).get(0);

        assertEquals("Collect honey", quest.getDisplayName());
        assertEquals(1, quest.getRequirements().size());
        assertEquals(0.25, quest.getRequirements().get(0).getProgress(), 1e-9);
    }

    @Test
    void progressAboveOne_isClampedToOne() {
        // The payload documents progress as [0, 1]; the provider is the one place that can enforce it.
        Map<String, List<QuestHudPayload.Requirement>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(new QuestHudPayload.Requirement("req", 1.5, "done")));

        assertEquals(1.0, QuestHudProvider.clampProgress(1.5), 1e-9);
    }

    @Test
    void negativeProgress_isClampedToZero() {
        assertEquals(0.0, QuestHudProvider.clampProgress(-0.5), 1e-9);
    }

    @Test
    void negativeZero_isNormalizedToPositiveZero() {
        // Lombok emits Double.compare for the primitive double, and that treats -0.0 as unequal to
        // 0.0. A provider oscillating between them would reopen the server's change-detection gate
        // and re-send the payload on every poll.
        assertEquals(0.0, Math.copySign(1.0, QuestHudProvider.clampProgress(-0.0)), 1e-9);
    }

    @Test
    void notANumber_becomesZero() {
        assertEquals(0.0, QuestHudProvider.clampProgress(Double.NaN), 1e-9);
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :plugin:test --tests "*QuestHudProviderTest*" --offline`
Expected: FAIL — `cannot find symbol: class QuestHudProvider`.

- [ ] **Step 3: Write the provider**

```java
package dev.matswuuu.simulator.quest;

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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the quest HUD snapshot for a player.
 *
 * <p>The HUD shows quests that are <em>available</em>: every parent complete, the quest itself not.
 * Completion is computed exactly as
 * {@link dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData#isCompleted()} computes it,
 * so the HUD and the quest menu can never disagree about whether a quest is done.
 */
public class QuestHudProvider {

    private final QuestService questService;
    private final RequirementService requirementService;

    public QuestHudProvider(QuestService questService, RequirementService requirementService) {
        this.questService = questService;
        this.requirementService = requirementService;
    }

    public QuestHudPayload snapshot(SimulatorPlayer player) {
        Map<String, List<QuestHudPayload.Requirement>> requirementsByQuest = new LinkedHashMap<>();
        Map<String, String> displayNamesByQuest = new LinkedHashMap<>();
        Map<String, List<String>> parentsByQuest = new LinkedHashMap<>();
        List<String> configOrder = new ArrayList<>();

        for (QuestBranchDefinition branch : questService.getQuestBranches()) {
            for (QuestDefinition definition : branch.getQuests()) {
                QuestRequirementContext context = new QuestRequirementContext(
                        player, player.getQuestStore().getQuest(definition.getId()).orElse(null));

                // Sorted because QuestDefinition#getRequirements is a Set: the client pairs
                // requirements to their rows by index, so the order has to be deterministic.
                List<QuestHudPayload.Requirement> requirements = sortedById(definition.getRequirements())
                        .stream()
                        .map(requirement -> toRow(
                                requirementService.getRequirementData(context, requirement)))
                        .toList();

                requirementsByQuest.put(definition.getId(), requirements);
                displayNamesByQuest.put(definition.getId(), definition.getDisplayName());
                parentsByQuest.put(definition.getId(), definition.getParents());
                configOrder.add(definition.getId());
            }
        }

        return new QuestHudPayload(select(
                requirementsByQuest, displayNamesByQuest, parentsByQuest, configOrder));
    }

    /**
     * Orders requirements so the client can pair them to their rows by index. Sorting by id is what
     * makes that pairing stable: {@code QuestDefinition#getRequirements} is a {@code Set} and
     * {@code docs/architecture.md} forbids depending on its iteration order.
     */
    static List<Requirement> sortedById(Collection<Requirement> requirements) {
        return requirements.stream()
                .sorted(Comparator.comparing(Requirement::getId))
                .toList();
    }

    /**
     * Projects the shared {@code RequirementData} onto the wire row.
     *
     * <p>The row carries no {@code BigNumber}: {@code BigNumber} has identity equality (its
     * {@code equals} methods are overloads, with no {@code equals(Object)}), so a payload containing
     * one would never compare equal to the previous snapshot and the server would re-send it on every
     * poll. It carries the preformatted {@code progressText} instead, so the colourised string is
     * produced once here rather than per client render.
     */
    private static QuestHudPayload.Requirement toRow(RequirementData data) {
        RequirementDescription description = data.getDescription();
        String displayName = description == null ? "" : description.getDisplayName();
        return new QuestHudPayload.Requirement(displayName, clampProgress(data.getProgress()), data.getProgressText());
    }

    /** Forces progress into [0, 1] and normalizes -0.0, which {@code Double.compare} treats as distinct. */
    static double clampProgress(double progress) {
        if (Double.isNaN(progress)) {
            return 0;
        }
        double clamped = Math.min(1, Math.max(0, progress));
        return clamped == 0 ? 0 : clamped;
    }

    static List<QuestHudPayload.Quest> select(Map<String, List<QuestHudPayload.Requirement>> requirementsByQuest,
                                              Map<String, String> displayNamesByQuest,
                                              Map<String, List<String>> parentsByQuest,
                                              List<String> configOrder) {
        Set<String> completed = new HashSet<>();
        for (Map.Entry<String, List<QuestHudPayload.Requirement>> entry : requirementsByQuest.entrySet()) {
            if (isCompleted(entry.getValue())) {
                completed.add(entry.getKey());
            }
        }

        List<QuestHudPayload.Quest> quests = new ArrayList<>();
        for (String questId : configOrder) {
            if (completed.contains(questId)) {
                continue;
            }
            // A null or dangling parent is treated as unsatisfied, so a missing parent can never
            // make a quest look available.
            List<String> parents = parentsByQuest.get(questId);
            if (parents == null || !completed.containsAll(parents)) {
                continue;
            }
            quests.add(new QuestHudPayload.Quest(
                    questId, displayNamesByQuest.get(questId), requirementsByQuest.get(questId)));
        }
        return quests;
    }

    private static boolean isCompleted(List<QuestHudPayload.Requirement> requirements) {
        // Vacuously true for an empty list, matching QuestMenuPayload.QuestData#isCompleted().
        // QuestDefinition#getRequirements is @NotEmpty so this cannot arise from config, but the
        // two views must agree by construction.
        return requirements.stream().allMatch(requirement -> requirement.getProgress() >= 1);
    }
}
```

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :plugin:test --tests "*QuestHudProviderTest*" --offline`
Expected: PASS, 10 tests. (Steps 5 and 6 add more.)

- [ ] **Step 5: Test the ordering and progress-clamping invariants**

The earlier draft of this step sorted a list with `Comparator.comparing(Requirement::getId)` and
asserted the result — that tests the JDK, not `QuestHudProvider`, and would pass no matter what the
provider did. Test the extracted method the provider actually calls instead. Add to
`QuestHudProviderTest`:

```java
    private static Requirement requirementWithId(String id) {
        Requirement requirement = new ResourceRequirement();
        requirement.setId(id);
        return requirement;
    }

    @Test
    void sortedById_ordersAscending() {
        List<Requirement> sorted = QuestHudProvider.sortedById(Arrays.asList(
                requirementWithId("zebra"), requirementWithId("apple"), requirementWithId("mango")));

        assertEquals(List.of("apple", "mango", "zebra"), sorted.stream()
                .map(Requirement::getId).toList());
    }

    @Test
    void sortedById_keepsAlreadySortedInputIntact() {
        List<Requirement> sorted = QuestHudProvider.sortedById(Arrays.asList(
                requirementWithId("a"), requirementWithId("b")));

        assertEquals(List.of("a", "b"), sorted.stream().map(Requirement::getId).toList());
    }

    @Test
    void sortedById_handlesEmptyInput() {
        assertEquals(0, QuestHudProvider.sortedById(List.of()).size());
    }
```

`Requirement` here is `dev.matswuuu.simulator.requirement.config.Requirement` — the config type, which
carries the `id` field. `ResourceRequirement` is a concrete subclass, so it instantiates directly.

Run: `./gradlew :plugin:test --tests "*QuestHudProviderTest*" --offline`
Expected: PASS, 17 tests.

- [ ] **Step 6: Verify the provider emits every wire field**

Gson builds the nested row through its no-arg constructor and only overwrites fields present in the
JSON, so a row missing a key decodes to a default rather than failing — on the client that is a blank
HUD line nobody can report. Add a test asserting `toRow` populates all three:

```java
    @Test
    void toRow_populatesEveryWireField() {
        RequirementDescription description = new RequirementDescription();
        description.setDisplayName("Honey");
        RequirementData data = new RequirementData();
        data.setDescription(description);
        data.setRequired(new BigNumber(2000));
        data.setCompleted(new BigNumber(500));
        data.setProgress(0.25);

        QuestHudPayload.Requirement row = QuestHudProvider.toRow(data);

        assertNotNull(row.getDisplayName(), "displayName must never be null");
        assertNotNull(row.getProgressText(), "progressText must never be null");
        assertEquals("Honey", row.getDisplayName());
        assertEquals(0.25, row.getProgress(), 1e-9);
    }

    @Test
    void toRow_toleratesAMissingDescription() {
        RequirementData data = new RequirementData();
        data.setRequired(new BigNumber(10));
        data.setCompleted(new BigNumber(10));
        data.setProgress(1.0);

        assertEquals("", QuestHudProvider.toRow(data).getDisplayName());
    }
```

`toRow` must therefore be package-private, not private. Add imports
`dev.matswuuu.simulator.number.BigNumber`,
`dev.matswuuu.simulator.requirement.RequirementData`,
`dev.matswuuu.simulator.requirement.RequirementDescription`, and
`static org.junit.jupiter.api.Assertions.assertNotNull`.

Run: `./gradlew :plugin:test --tests "*QuestHudProviderTest*" --offline`
Expected: PASS, 19 tests.

- [ ] **Step 7: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java \
        plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java
git commit -m "feat(quest): select the quests the HUD shows"
```

---

### Task 3: Client-side pin and collapse state

**Files:**
- Create: `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudState.java`
- Create: `mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudStateTest.java`

**Interfaces:**
- Consumes: `com.google.gson.JsonObject`, `com.google.gson.JsonArray` (both already used by `NotificationService` in `:mod`).
- Produces:
  - `public void load(JsonObject data)`
  - `public void save(JsonObject data)`
  - `public boolean isPinned(String questId)` — true when absent from `hidden`.
  - `public boolean isCollapsed(String questId)`
  - `public void setPinned(String questId, boolean pinned)`
  - `public void toggleCollapsed(String questId)`

- [ ] **Step 1: Write the failing tests**

```java
package dev.matswuuu.simulator.quest.hud;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestHudStateTest {

    private static QuestHudState loaded(String json) {
        QuestHudState state = new QuestHudState();
        state.load(JsonParser.parseString(json).getAsJsonObject());
        return state;
    }

    @Test
    void absentState_defaultsToPinnedAndExpanded() {
        QuestHudState state = loaded("{}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void emptyStateObject_defaultsToPinnedAndExpanded() {
        QuestHudState state = loaded("{\"questHud\":{}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void hiddenQuest_isUnpinned() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\"]}}");

        assertFalse(state.isPinned("a"));
        assertTrue(state.isPinned("b"));
    }

    @Test
    void collapsedQuest_isCollapsed() {
        QuestHudState state = loaded("{\"questHud\":{\"collapsed\":[\"a\"]}}");

        assertTrue(state.isCollapsed("a"));
        assertFalse(state.isCollapsed("b"));
    }

    @Test
    void pinAndCollapse_areIndependent() {
        QuestHudState state = new QuestHudState();

        state.setPinned("a", false);
        state.toggleCollapsed("a");

        assertFalse(state.isPinned("a"));
        assertTrue(state.isCollapsed("a"));
    }

    @Test
    void toggleCollapsed_flipsBothWays() {
        QuestHudState state = new QuestHudState();

        state.toggleCollapsed("a");
        assertTrue(state.isCollapsed("a"));

        state.toggleCollapsed("a");
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void setPinned_true_clearsHidden() {
        QuestHudState state = new QuestHudState();
        state.setPinned("a", false);
        state.setPinned("a", true);

        assertTrue(state.isPinned("a"));
    }

    @Test
    void roundTrip_preservesHiddenAndCollapsed() {
        QuestHudState state = new QuestHudState();
        state.setPinned("hidden-quest", false);
        state.toggleCollapsed("flat-quest");

        JsonObject data = new JsonObject();
        state.save(data);

        QuestHudState restored = new QuestHudState();
        restored.load(data);

        assertFalse(restored.isPinned("hidden-quest"));
        assertTrue(restored.isCollapsed("flat-quest"));
        assertTrue(restored.isPinned("flat-quest"));
        assertFalse(restored.isCollapsed("hidden-quest"));
    }

    @Test
    void savingTwice_doesNotDuplicateEntries() {
        QuestHudState state = new QuestHudState();
        state.setPinned("a", false);

        JsonObject data = new JsonObject();
        state.save(data);
        state.save(data);

        QuestHudState restored = new QuestHudState();
        restored.load(data);

        assertFalse(restored.isPinned("a"));
    }

    @Test
    void malformedArray_fallsBackToDefaults() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":\"not-an-array\"}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void unknownIdsInState_doNotBreakResolution() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"ghost\"],\"collapsed\":[\"ghost\"]}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :mod:test --tests "*QuestHudStateTest*" --offline`
Expected: FAIL — `cannot find symbol: class QuestHudState`.

Note: `:mod:compileJava` is broken at this point, so `:mod:test` will report the 30 pre-existing errors too. Read the output for `QuestHudStateTest` specifically; fix Tasks 5-7 to clear the rest.

- [ ] **Step 3: Write the state holder**

```java
package dev.matswuuu.simulator.quest.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which quest HUD cards the player has hidden, and which they have folded down to their title.
 *
 * <p>Presentation state, not game state: the server still owns every quest's content, so this can
 * live client-side without the client becoming authoritative. Persisted through
 * {@code Mod.getData()}, the same store {@code NotificationService} uses for its history.
 */
public class QuestHudState {

    private static final String KEY = "questHud";
    private static final String HIDDEN = "hidden";
    private static final String COLLAPSED = "collapsed";

    private final Set<String> hidden = new LinkedHashSet<>();
    private final Set<String> collapsed = new LinkedHashSet<>();

    public void load(JsonObject data) {
        if (data == null || !data.has(KEY) || !data.get(KEY).isJsonObject()) {
            return;
        }
        JsonObject state = data.getAsJsonObject(KEY);
        readInto(state, HIDDEN, hidden);
        readInto(state, COLLAPSED, collapsed);
    }

    private static void readInto(JsonObject state, String field, Set<String> target) {
        if (!state.has(field) || !state.get(field).isJsonArray()) {
            return;
        }
        for (JsonElement element : state.getAsJsonArray(field)) {
            target.add(element.getAsString());
        }
    }

    public void save(JsonObject data) {
        JsonObject state = new JsonObject();
        state.add(HIDDEN, toArray(hidden));
        state.add(COLLAPSED, toArray(collapsed));
        data.add(KEY, state);
    }

    private static JsonArray toArray(Set<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    public boolean isPinned(String questId) {
        return !hidden.contains(questId);
    }

    public boolean isCollapsed(String questId) {
        return collapsed.contains(questId);
    }

    public void setPinned(String questId, boolean pinned) {
        if (pinned) {
            hidden.remove(questId);
        } else {
            hidden.add(questId);
        }
    }

    public void toggleCollapsed(String questId) {
        if (!collapsed.remove(questId)) {
            collapsed.add(questId);
        }
    }
}
```

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :mod:test --tests "*QuestHudStateTest*" --offline`
Expected: PASS, 11 tests. Other `:mod` compile errors from the beeswarm copies remain until Tasks 5-7.

- [ ] **Step 5: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudState.java \
        mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudStateTest.java
git commit -m "feat(quest): add client-local quest HUD pin and collapse state"
```

---

### Task 4: Notification visibility hook

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/notification/NotificationService.java`

**Interfaces:**
- Consumes: nothing new.
- Produces: `public void addVisibilityListener(Consumer<Boolean> listener)` — registers a listener and immediately invokes it with the current visibility, so subscribers do not depend on registration order.

- [ ] **Step 1: Add the listener registry**

Add the field next to `socialOffset` in `NotificationService`:

```java
    private final List<Consumer<Boolean>> visibilityListeners = new ArrayList<>();
    private boolean notificationsVisible;
```

and add `import java.util.function.Consumer;` alongside the existing `java.util.*` imports.

- [ ] **Step 2: Fire only on change**

Replace the body of `updateContainerVisibility()` with:

```java
    private void updateContainerVisibility() {
        if (notificationContainer == null) {
            return;
        }

        GameSettings settings = Enginex.getGameSettings();
        if (settings.isSocialsMenuOpened()) {
            return;
        }

        boolean visible = settings.isDebugInfoHidden()
                && !settings.isSocialsCategoryOpened()
                && notificationContainer.getEnabledChildrenCount() > 0;

        notificationContainer.setEnabled(visible);
        publishVisibility(visible);
    }

    /**
     * Notifies subscribers only on a change. This runs every game tick, so firing unconditionally
     * would call every listener 20 times a second. A toast is removed from the container only once
     * its hide animation completes, so {@code visible} only returns to false once the corner is
     * genuinely clear.
     */
    private void publishVisibility(boolean visible) {
        if (visible == notificationsVisible) {
            return;
        }
        notificationsVisible = visible;
        for (Consumer<Boolean> listener : visibilityListeners) {
            listener.accept(visible);
        }
    }

    public void addVisibilityListener(Consumer<Boolean> listener) {
        visibilityListeners.add(listener);
        listener.accept(notificationsVisible);
    }
```

- [ ] **Step 3: Verify it compiles**

Run: `./gradlew :mod:compileJava --offline`
Expected: only the 30 pre-existing beeswarm errors remain; no new errors from `NotificationService`.

- [ ] **Step 4: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/notification/NotificationService.java
git commit -m "feat(notification): expose a visibility listener for corner arbitration"
```

---

### Task 5: Rewrite `QuestHudRequirementElement`

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElement.java` (full rewrite — delete the beeswarm copy first)

**Interfaces:**
- Consumes: `QuestHudPayload.Requirement` (Task 1) — `getDisplayName()`, `getProgressText()`,
  `getProgress()`. **Not** `RequirementData`: the wire carries no `BigNumber`, so the client cannot
  rehydrate one, and the colourised completion line arrives preformatted as `progressText`.
- Produces:
  - `public QuestHudRequirementElement(QuestHudPayload.Requirement requirement)`
  - `public void update(QuestHudPayload.Requirement requirement)`
  - `static double fraction(double progress)` — package-private, for tests.

- [ ] **Step 1: Write the failing test for the progress fraction**

The server already computes and clamps the fraction, so the client's job is to not trust it blindly:
`ProgressBar`'s own clamp lets `NaN` through, and a `double` field decoded from a partial payload
defaults to `0.0` rather than failing.

Create `mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElementTest.java`:

```java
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
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :mod:test --tests "*QuestHudRequirementElementTest*" --offline`
Expected: FAIL — `cannot find symbol: method fraction`.

- [ ] **Step 3: Rewrite the element**

Overwrite `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElement.java`:

```java
package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.val;

/**
 * One requirement row: what it asks for, a progress bar, and the completion line.
 *
 * <p>All three texts arrive from the server. {@code displayName} is already localized per profile,
 * and {@code progressText} is already formatted and colourised by
 * {@code RequirementData.getProgressText()} — there is no i18n key table or number formatter on the
 * client to reach for.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHudRequirementElement extends VerticalLayout {

    static final int WIDTH = 280;

    ProgressBar progressBar;
    Text completionText;

    public QuestHudRequirementElement(QuestHudPayload.Requirement requirement) {
        this.completionText = new Text(text(requirement.getProgressText()))
                .setClientAutoSkip(WIDTH);
        this.progressBar = new ProgressBar()
                .setCarveSize(2)
                .setSize(new V3(WIDTH, 8))
                .setOriginAndAlign(Relative.BOTTOM);
        progressBar.getBar().setColor(Palette.GREEN);

        setSpacing(10);
        addChild(new Text(text(requirement.getDisplayName()))
                .setClientAutoSkip(WIDTH), progressBar, completionText);

        update(requirement);
    }

    /**
     * Gson leaves a field absent from the JSON at its default, so a row from an older or partial
     * payload decodes with null text rather than failing. Render that as an empty line instead of
     * handing null to the text element.
     */
    private static String text(String value) {
        return value == null ? "" : value;
    }

    public void update(QuestHudPayload.Requirement requirement) {
        completionText.setValue(text(requirement.getProgressText()));
        progressBar.setProgress(fraction(requirement.getProgress()));
    }

    /**
     * Completed share, clamped to 0-1. The server already clamps, so this is defence in depth:
     * ProgressBar's own clamp lets NaN through, and a partial payload decodes progress as 0.0.
     */
    static double fraction(double progress) {
        if (Double.isNaN(progress)) {
            return 0;
        }
        return Math.min(1, Math.max(0, progress));
    }

}
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :mod:test --tests "*QuestHudRequirementElementTest*" --offline`
Expected: PASS, 6 tests.

- [ ] **Step 5: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElement.java \
        mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElementTest.java
git commit -m "feat(quest): render a HUD row per quest requirement"
```

---

### Task 6: Rewrite `QuestHudElement`

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudElement.java` (full rewrite)

**Interfaces:**
- Consumes: `QuestHudRequirementElement` (Task 5), `QuestHudPayload.Requirement` (Task 1).
- Produces:
  - `public QuestHudElement(String questId, String displayName, Consumer<String> onTogglePin, Consumer<String> onToggleCollapse)`
  - `public void update(List<QuestHudPayload.Requirement> requirements)` — rebuilds rows when the requirement count changes, otherwise updates in place.
  - `public void setPinned(boolean pinned)`
  - `public void setCollapsed(boolean collapsed)`

Callbacks rather than a reference to the owning service, so the element holds no reference back up the tree.

- [ ] **Step 1: Write the failing test for the rebuild rule**

Create `mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudElementTest.java`:

```java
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
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :mod:test --tests "*QuestHudElementTest*" --offline`
Expected: FAIL — `cannot find symbol: method needsRebuild`.

- [ ] **Step 3: Rewrite the element**

Overwrite `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudElement.java`:

```java
package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.val;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * One quest card: title, collapse and unpin controls, and the requirement rows.
 *
 * <p>Collapsing hides the rows via {@code setEnabled(false)}, which also stops the parent layout from
 * rescaling them — the behaviour copied from beeswarm, and the reason collapse and unpin are both
 * just an enabled flag.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHudElement extends VerticalLayout {

    private static final String COLLAPSE_GLYPH = "\uE0DB";
    private static final String EXPAND_GLYPH = "\uE40D";
    private static final String UNPIN_GLYPH = "\uE0EC";
    private static final String COLLAPSE_TOOLTIP = "Скрыть требования";
    private static final String EXPAND_TOOLTIP = "Показать требования";
    private static final String UNPIN_TOOLTIP = "Открепить задание";

    List<QuestHudRequirementElement> requirementElements;

    Text stateText;
    VerticalLayout requirementLayout;

    public QuestHudElement(String questId,
                           String displayName,
                           Consumer<String> onTogglePin,
                           Consumer<String> onToggleCollapse) {
        this.requirementElements = new ArrayList<>();

        val titleText = new Text(displayName)
                .setClientAutoSkip(QuestHudRequirementElement.WIDTH)
                .setOriginAndAlign(Relative.LEFT);

        this.stateText = new Text(COLLAPSE_GLYPH)
                .setTooltip(COLLAPSE_TOOLTIP)
                .setOriginAndAlign(Relative.RIGHT);
        stateText.registerEvent(MouseLeftClickEvent.class, event -> onToggleCollapse.accept(questId));

        // One-arg setTooltip on purpose: the two-arg overload's boolean is isTooltipChatScreenOnly,
        // so passing true hides the tooltip everywhere except while the chat screen is open.
        val unpinText = new Text(UNPIN_GLYPH)
                .setTooltip(UNPIN_TOOLTIP)
                .setOriginAndAlign(Relative.RIGHT);
        unpinText.registerEvent(MouseLeftClickEvent.class, event -> onTogglePin.accept(questId));

        val rightLayout = new HorizontalLayout()
                .setSpacing(8)
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(stateText, unpinText);
        val textContainer = new Container()
                .setSize(new V3(QuestHudRequirementElement.WIDTH, 16))
                .addChild(titleText, rightLayout);

        this.requirementLayout = new VerticalLayout()
                .setSpacing(10);

        setInset(14);
        setSpacing(14);
        setCarveSize(2);
        setColor(Palette.BLACK_62);
        addChild(textContainer, requirementLayout);
    }

    /**
     * Refreshes the rows. The server emits requirements sorted by id, so an unchanged count means
     * the same requirements in the same order and the rows can be updated in place — which preserves
     * element identity and lets ProgressBar animate. A changed count means the quest's requirements
     * changed and the rows have to be rebuilt.
     */
    public void update(List<QuestHudPayload.Requirement> requirements) {
        List<QuestHudPayload.Requirement> rows = requirements == null
                ? Collections.<QuestHudPayload.Requirement>emptyList() : requirements;
        if (needsRebuild(requirementElements.size(), rows.size())) {
            rebuild(rows);
            return;
        }
        for (int index = 0; index < rows.size(); index++) {
            requirementElements.get(index).update(rows.get(index));
        }
    }

    static boolean needsRebuild(int currentRows, int incomingRows) {
        return currentRows != incomingRows;
    }

    private void rebuild(List<QuestHudPayload.Requirement> requirements) {
        requirementLayout.clearChildren();
        requirementElements.clear();
        for (QuestHudPayload.Requirement requirement : requirements) {
            val element = new QuestHudRequirementElement(requirement);
            requirementElements.add(element);
            requirementLayout.addChild(element);
        }
    }

    public void setPinned(boolean pinned) {
        setEnabled(pinned);
    }

    public void setCollapsed(boolean collapsed) {
        stateText.setValue(collapsed ? EXPAND_GLYPH : COLLAPSE_GLYPH)
                .setTooltip(collapsed ? EXPAND_TOOLTIP : COLLAPSE_TOOLTIP);
        requirementLayout.setEnabled(!collapsed);
    }
}
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :mod:test --tests "*QuestHudElementTest*" --offline`
Expected: PASS, 5 tests.

- [ ] **Step 5: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudElement.java \
        mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudElementTest.java
git commit -m "feat(quest): render a HUD card per available quest"
```

---

### Task 7: Rewrite `QuestHud`, fold the HUD into `QuestMenuManager`, and make `:mod` compile

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java` (full rewrite)
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java`
- Modify: `mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java` (no change expected)

**Interfaces:**
- Consumes: `QuestHudPayload` (Task 1); `QuestHudElement` (Task 6) — ctor
  `(String, String, Consumer<String>, Consumer<String>)`, `update(List<Requirement>)`,
  `setDisplayName(String)`, `setPinned(boolean)`, `setCollapsed(boolean)`;
  `QuestHudState` (Task 3) — `load`/`save`/`isPinned`/`isCollapsed`/`setPinned`/`toggleCollapsed`;
  `NotificationService.addVisibilityListener(Consumer<Boolean>)` (Task 4);
  `dev.matswuuu.simulator.element.HudService.registerHudUpdater`.
- Produces: the client half of the coupled registration pair completed by Task 8.

**This is the gate task.** `QuestHud.java` is the last file blocking `:mod:compileJava`, so nothing in
`:mod` can be tested until this lands.

**Two amendments from Task 6's review are binding requirements, not optional polish.** The
`QuestHudElement` javadoc already claims a config rename reaches the client through `setDisplayName`, and
that claim is false until this task calls it. Because the row's name refresh is a separate public setter
rather than folded into `update`, omitting the call reintroduces that bug with a fully green suite.

- [ ] **Step 1: Rewrite `QuestHud`**

Overwrite `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java`:

```java
package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.val;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Root of the quest HUD: a top-right stack of {@link QuestHudElement} cards.
 *
 * <p>The corner is shared with {@code NotificationService}, which renders in PostOverlay and would
 * otherwise draw toasts over these cards. Rather than negotiating space, {@link #setSuppressed} hands
 * the corner over: the HUD is hidden for as long as anything is showing.
 *
 * <p>Hiding a card is only reversible through {@link #setRevealHidden}. Unpinning disables the card, and
 * a disabled EngineX element neither renders nor dispatches clicks — so without a way to reveal the
 * hidden ones, an unpin would be a one-way door whose state outlives the session.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHud extends VerticalLayout {

    private static final double SOCIALS_OFFSET = -80;
    private static final double X = -16;
    private static final double Y = 16;
    private static final String REVEAL_GLYPH = "\uE3FE";
    private static final String HIDE_GLYPH = "\uE3F2";
    private static final String REVEAL_TOOLTIP = "Показать откреплённые задания";
    private static final String HIDE_TOOLTIP = "Скрыть откреплённые задания";

    Map<String, QuestHudElement> questMap;
    Consumer<String> onTogglePin;
    Consumer<String> onToggleCollapse;
    Runnable onToggleReveal;
    Text revealText;
    // @FieldDefaults(makeFinal = true) makes EVERY non-static field final, primitives included, so
    // these two mutable flags need @NonFinal. (Fields that are never reassigned must NOT carry it.)
    @NonFinal
    boolean revealHidden;
    @NonFinal
    boolean anyHidden;

    public QuestHud(Consumer<String> onTogglePin,
                    Consumer<String> onToggleCollapse,
                    Runnable onToggleReveal) {
        this.questMap = new LinkedHashMap<>();
        this.onTogglePin = onTogglePin;
        this.onToggleCollapse = onToggleCollapse;
        this.onToggleReveal = onToggleReveal;

        setSpacing(10);
        setPos(new V3(X, Y));
        setOriginAndAlign(Relative.TOP_RIGHT);
        setSkipRenderWhenPlayerListOpen(true);

        // Starts disabled: the server's first payload can arrive a tick or more after Overlay.add, and
        // an enabled control before then would be clickable with nothing behind it. The initial glyph
        // must be REVEAL, because revealHidden is false here and that is the action available.
        this.revealText = new Text(REVEAL_GLYPH)
                .setTooltip(REVEAL_TOOLTIP)
                .setOriginAndAlign(Relative.LEFT)
                .setEnabled(false);
        revealText.registerEvent(MouseLeftClickEvent.class, event -> onToggleReveal.run());
        addChild(revealText);

        registerEvent(SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? SOCIALS_OFFSET : X));
    }

    /**
     * Reconciles the rendered cards against a snapshot.
     *
     * <p>A null {@code quests} list is reachable through the all-args constructor or from an explicit
     * {@code "quests": null}. Gson does run the no-args constructor and its field initializer, so an
     * absent key decodes to an empty list rather than null. {@code mod}'s
     * {@code HudService.invokeUpdater} neither null-checks nor catches, so a null list would surface as a
     * client crash rather than a degraded HUD — clear the cards instead.
     *
     * <p>Applying pin and collapse on every payload is what makes the state survive a quest leaving
     * and coming back.
     */
    public void apply(QuestHudPayload payload, QuestHudState state) {
        if (payload == null || payload.getQuests() == null) {
            clear();
            return;
        }

        Map<String, QuestHudPayload.Quest> incoming = new LinkedHashMap<>();
        for (QuestHudPayload.Quest quest : payload.getQuests()) {
            if (quest == null || quest.getId() == null) {
                continue;
            }
            incoming.put(quest.getId(), quest);
        }

        for (Iterator<Map.Entry<String, QuestHudElement>> it = questMap.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, QuestHudElement> entry = it.next();
            if (!incoming.containsKey(entry.getKey())) {
                removeChild(entry.getValue());
                it.remove();
            }
        }

        anyHidden = false;
        for (Map.Entry<String, QuestHudPayload.Quest> entry : incoming.entrySet()) {
            String questId = entry.getKey();
            val quest = entry.getValue();
            QuestHudElement element = questMap.get(questId);
            if (element == null) {
                element = new QuestHudElement(
                        questId, quest.getDisplayName(), onTogglePin, onToggleCollapse);
                questMap.put(questId, element);
                addChild(element);
            }
            // Required, not optional: the title and each row's name are constructor-only on the
            // element, so without this a config rename never reaches the screen.
            element.setDisplayName(quest.getDisplayName());
            element.update(quest.getRequirements());

            boolean pinned = state.isPinned(questId);
            if (!pinned) {
                anyHidden = true;
            }
            // While revealing, hidden cards stay enabled so their unpin glyph is clickable again.
            element.setPinned(pinned || revealHidden);
            element.setCollapsed(state.isCollapsed(questId));
        }

        revealText.setEnabled(anyHidden);
        revealText.setValue(revealHidden ? HIDE_GLYPH : REVEAL_GLYPH);
        revealText.setTooltip(revealHidden ? HIDE_TOOLTIP : REVEAL_TOOLTIP);
    }

    private void clear() {
        for (QuestHudElement element : questMap.values()) {
            removeChild(element);
        }
        questMap.clear();
        anyHidden = false;
        revealText.setEnabled(false);
    }

    /**
     * Reveals the hidden cards so they can be re-pinned. Flipping this needs no new payload: the
     * caller re-renders from the last snapshot.
     */
    public void setRevealHidden(boolean revealHidden) {
        this.revealHidden = revealHidden;
    }

    public boolean isRevealHidden() {
        return revealHidden;
    }

    /**
     * Hands the top-right corner to notifications while {@code suppressed} is true. Cards keep
     * their state; they just stop rendering, so the HUD reappears intact.
     *
     * <p>Alpha rather than {@code setEnabled(false)}: a layout's {@code rescale()} skips disabled
     * children, so disabling the root would stop the cards from being sized. {@code GuideHud}
     * toggles alpha for the same reason.
     */
    public void setSuppressed(boolean suppressed) {
        setAlpha(suppressed ? 0 : 1);
    }
}
```

- [ ] **Step 2: Fold the HUD into `QuestMenuManager`**

The HUD ships inside `QuestMenuManager` rather than as a `QuestHudService` bean. Both halves are
driven by the same server snapshot and answer to the same feature, so a second owner would have
split a lifecycle that is already shared. `QuestMenuManager` was already registered, so this task
touches no other bean.

Replace `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java` with:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.quest.hud.QuestHud;
import dev.matswuuu.simulator.quest.hud.QuestHudState;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.Overlay;

/**
 * Owns both halves of the quest client UI: the menu, which is opened on demand, and the HUD, which
 * is always resident. One bean rather than two because both are driven by the same server snapshot
 * and both answer to the same feature — the split the {@code quest.hud} package still draws is
 * between the elements and their lifecycle owner, not between two owners.
 */
public class QuestMenuManager implements Bean {

    private final QuestMenu questMenu = new QuestMenu();

    private final QuestHudState state = new QuestHudState();

    private QuestHud questHud;

    private volatile QuestHudPayload lastPayload;

    @Override
    public void init() {
        MessageService.registerListener(
                QuestMenuPayload.class, QuestMenuPayload.OPEN_MENU,
                payload -> {
                    questMenu.setPayload(payload);
                    questMenu.open();
                }
        );

        state.load(SimulatorMod.get().getData());

        questHud = new QuestHud(this::togglePin, this::toggleCollapse, this::toggleReveal);

        // HudService's updaters map is field-initialised and only read when a payload arrives, so
        // registering during mod load is what closes the window in which "quest-hud" is an unknown id
        // and invokeUpdater would throw IllegalStateException. That holds regardless of whether this
        // init runs before or after HudService's own.
        Mod.get().getBean(HudService.class)
                .registerHudUpdater(QuestHudPayload.KEY, QuestHudPayload.class, this::apply);

        Mod.get().getBean(NotificationService.class)
                .addVisibilityListener(questHud::setSuppressed);

        // Deferred: Overlay.add during construction races the render context being available.
        Enginex.getMinecraft().execute(() -> Overlay.add(questHud));
    }

    @Override
    public void destroy() {
        state.save(SimulatorMod.get().getData());
        if (questHud != null) {
            Overlay.remove(questHud);
        }
    }

    private void apply(QuestHudPayload payload) {
        if (payload == null) {
            return;
        }
        lastPayload = payload;
        if (questHud == null) {
            return;
        }
        questHud.apply(payload, state);
    }

    private void togglePin(String questId) {
        state.setPinned(questId, !state.isPinned(questId));
        reapply();
    }

    private void toggleCollapse(String questId) {
        state.toggleCollapsed(questId);
        reapply();
    }

    private void toggleReveal() {
        if (questHud == null) {
            return;
        }
        questHud.setRevealHidden(!questHud.isRevealHidden());
        reapply();
    }

    /** Re-renders from the last snapshot so a toggle takes effect without waiting for the next push. */
    private void reapply() {
        if (questHud != null && lastPayload != null) {
            questHud.apply(lastPayload, state);
        }
    }

}
```

`apply` is private because `this::apply` is its only consumer — the HUD updater registration. The
`questHud != null` guard in `toggleReveal` is load-bearing even though `questHud` is assigned before
`Overlay.add` is scheduled: the callback runs from enginex event dispatch, and a throw there would
propagate out of the tick body that `NotificationService` drives.

This also drops the four dead `pin` / `unpin` / `collapse` / `expand` privates, which called
`questMenu.pin(...)` and `questMenu.unpin(...)` — neither exists on this repo's `QuestMenu`, which is
an `AbstractCanvasMenu` graph canvas exposing only `open()` and `setPayload()`. It also drops the
`Overlay.add(questMenu)` line added in the working tree: `AbstractCanvasMenu` installs its own root
element through `GuiScreenResize`, so adding the screen to `Overlay` too risks a double render.

The re-pin affordance deliberately lives on the HUD, not the menu: `QuestMenu` is an 847-line graph
canvas and this port is scoped to the HUD.

- [ ] **Step 3: Confirm `SimulatorMod` needs no change**

`registerBean(new QuestMenuManager());` is already in `SimulatorMod.registerBeans()`, and it is
registered after both `HudService` and `NotificationService`. Do not move it: `Mod.asyncOnLoad()`
runs `registerBeans()` to completion before any `init()`, so the `Mod.get().getBean(...)` calls
inside `init()` resolve regardless of the order `initBeans()` walks its `HashMap`.

Verify nothing still references a deleted class:

```bash
grep -rn "QuestHudService" mod/src/main/java
```

Expected: no matches.

- [ ] **Step 4: Verify the client compiles — this is the gate for the whole port**

Run: `./gradlew :mod:compileJava --offline`
Expected: **BUILD SUCCESSFUL**. The baseline is 30 errors, all from the unresolved `dev.matswuuu.beeswarm`
package plus `QuestMenuManager`'s `new QuestHud()`.

- [ ] **Step 5: Run the accumulated client suite for the first time**

`QuestHudStateTest` additionally needs a **test-scoped** Gson dependency in `mod/build.gradle.kts`:
enginex puts Gson on the compile classpath as Maven `provided`, so it is absent at test *runtime* and
`QuestHudStateTest` fails with `NoClassDefFoundError: com/google/gson/JsonElement`. Add
`testImplementation("com.google.code.gson:gson:2.14.0")`, mirroring the identical line and version pin
already in `commons/build.gradle.kts`.

Run: `./gradlew :mod:test --offline`
Expected: BUILD SUCCESSFUL. This is the first moment `QuestHudStateTest` (22 tests),
`QuestHudRequirementElementTest` (6) and `QuestHudElementTest` (9) execute under Gradle rather than on a
direct-JDK harness, so it also validates JUnit discovery in `:mod` for the first time. The pre-existing
`QuestListElementTest` and `GraphPathFinderTest` must still pass.

- [ ] **Step 6: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java \
        mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java
git commit -m "feat(quest): add the quest HUD client service"
```

**Do not deploy at this point.** The server half is Task 8, and the two halves are a coupled pair.

---

### Task 8: Server registration and end-to-end verification

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java`

**Interfaces:**
- Consumes: `QuestHudProvider` (Task 2), `QuestHudPayload.KEY` (Task 1), `dev.matswuuu.simulator.player.hud.HudService.registerDataProvider`.
- Produces: the server half of the coupled pair. **This task must ship together with Task 7.**

- [ ] **Step 1: Add the field**

In `SimulatorModule`, next to `protected QuestService questService;` add:

```java
    protected QuestHudProvider questHudProvider;
```

- [ ] **Step 2: Construct and register the provider**

Immediately after the existing `this.hudService = new HudService(messageService);` line add:

```java
        this.questHudProvider = new QuestHudProvider(questService, requirementService);
        this.hudService.registerDataProvider(
                QuestHudPayload.KEY, player -> questHudProvider.snapshot(player));
```

`questService` is created earlier in the same method, so this ordering is satisfied. Add the import
`dev.matswuuu.simulator.quest.payload.QuestHudPayload;`.

Note `registerDataProvider` is declared `<T extends SimulatorPlayer> registerDataProvider(String,
Function<T, ?>)`, and the 20-tick poll invokes it with a `SimulatorPlayer`, so the lambda parameter
is inferred without a cast.

- [ ] **Step 3: Verify every module compiles**

Run: `./gradlew :commons:compileJava :mod:compileJava :plugin:compileJava --offline`
Expected: BUILD SUCCESSFUL for all three.

- [ ] **Step 4: Verify every module's tests pass**

Run: `./gradlew :commons:test :mod:test :plugin:test --offline`
Expected: BUILD SUCCESSFUL, including the pre-existing `plugin` test suite.

- [ ] **Step 5: Confirm the coupled registration is symmetric**

The client throws `IllegalStateException("No hud updater found for " + id)` for any key it does not
recognise, and the server sends nothing while no provider is registered. Verify both halves landed:

```bash
grep -n "QuestHudPayload.KEY" plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java \
                        mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java
```

Expected: exactly two matches, one per module, both referencing `QuestHudPayload.KEY`. A match in
only one module means the pair is broken and the client will throw on every `sim:update-hud` payload.

- [ ] **Step 6: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java
git commit -m "feat(quest): push the quest HUD snapshot to clients"
```

- [ ] **Step 7: Manual smoke test**

Not covered by any automated test, and not covered by CI. With the server and a client running:

1. Join with the mod loaded. The HUD should be invisible at first — no quest is available while the
   parent chain is incomplete.
2. Run `/quests`. Nodes whose parents are complete and which are not themselves complete should
   appear as cards in the top-right.
3. Trigger a toast. The HUD should vanish for as long as the toast is up and return once it is gone.
4. Click the collapse glyph. The requirement rows fold away; the tooltip reads "Показать требования".
   Hover it — the tooltip must be visible without holding the chat screen.
5. Click the unpin glyph. The card disappears, and the reveal glyph appears at the top of the stack.
6. Click the reveal glyph. The hidden cards come back, still clickable.
7. Click unpin again on the reappeared card. This is the round trip that must work — unpin has to be
   reversible, because the hidden state is persisted and a disabled EngineX element dispatches no clicks.
8. Reconnect. The pinned and collapsed choices must persist.
9. Edit a quest's `displayName` in config and reload. The card's title, and each requirement row's name,
   must update **without** the card being rebuilt or the quest leaving the screen. Nothing but this step
   covers it: deleting the `setDisplayName` call compiles clean and fails silently.
10. Complete a quest's requirements. It should drop off the HUD on the next update tick.

## Notes for the executor

- **The two halves ship together.** Tasks 7 and 8 are one atomic change. Between them the client
  throws on every `sim:update-hud` payload, because the server sends a key the client has no updater
  for. Do not deploy or hand off between the two.
- **Do not fix the quest progress pipeline.** It is tempting — `QuestRequirementDelegateListener`
  passes the quest id where the requirement id belongs, and `PlayerQuestStore` is never populated.
  That is real and worth a separate change, but out of scope here. The HUD renders whatever
  `RequirementService.getRequirementData` returns, which is what the quest menu already renders.
- **Expect a mixture of progress values.** Requirement types whose handler overrides `getCompleted`
  (`ResourceRequirementHandler`, `RebirthRequirementHandler`) read global player state and show real
  progress. Types routed through `QuestRequirementContext.HANDLER` read the unpopulated store and
  show zero. That is pre-existing behaviour, not a regression from this port.
- **`QuestHudRequirementElement.WIDTH` is package-private on purpose** so `QuestHudElement` shares
  one width constant instead of duplicating the magic number 280.
- **If `:mod:compileJava` still reports beeswarm errors after Task 7**, something was not fully
  rewritten. The three copied files are staged in git from before this work started, so check that
  each was overwritten rather than edited.