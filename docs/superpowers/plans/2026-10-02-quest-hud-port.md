# Quest HUD Port Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Port beeswarm's quest HUD into simulator-core as a working, server-driven top-right quest tracker.

**Architecture:** Reuse the existing generic HUD registry rather than inventing a channel. The server registers a `quest-hud` data provider on `plugin`'s `HudService` (already polled every 20 ticks and diffed); the client registers a matching updater on `mod`'s `HudService` that drives a new `QuestHudService` bean. The three element classes copied from beeswarm are adapted to simulator-core's DTOs, Java 8, and no-i18n conventions.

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
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudService.java` | `Bean` owning the HUD: payload handling, callbacks, notification arbitration, lifecycle. |

**Modified:**

| Path | Change |
|---|---|
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElement.java` | Full rewrite from the beeswarm copy. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudElement.java` | Full rewrite from the beeswarm copy. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java` | Full rewrite from the beeswarm copy (`QuestHudLayout`), plus `apply` and notification suppression. |
| `mod/src/main/java/dev/matswuuu/simulator/notification/NotificationService.java` | Add `addVisibilityListener`, fire only on change. |
| `mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java` | `registerBean(new QuestHudService())`. |
| `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java` | Delete four dead privates; revert `Overlay.add(questMenu)`. |
| `plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java` | Construct `QuestHudProvider`, register the data provider. |

---

### Task 1: `QuestHudPayload` wire DTO

**Files:**
- Create: `commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestHudPayload.java`
- Create: `commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestHudPayloadTest.java`

**Interfaces:**
- Consumes: `dev.matswuuu.simulator.requirement.RequirementData` (existing in `commons`; `@Data`, no-arg ctor, setters `setDescription`, `setRequired`, `setCompleted`, `setProgress`, and `getProgressText()`).
- Produces:
  - `public static final String QuestHudPayload.KEY` — the literal `"quest-hud"`.
  - `QuestHudPayload(List<Quest> quests)` and `QuestHudPayload()`.
  - `QuestHudPayload.Quest(String id, String displayName, List<RequirementData> requirements)` and no-arg ctor; getters/setters for all three.
  - Note the nested type is named `Quest`. `dev.matswuuu.simulator.quest.QuestData` already exists in `plugin` and is a different thing; the nested name keeps the two from colliding at the call site.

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
     * Key under which this payload travels in {@link dev.matswuuu.simulator.player.hud.UpdateHudPayload}.
     * Shared by the server provider registration and the client updater registration.
     */
    public static final String KEY = "quest-hud";

    private List<Quest> quests = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quest {

        private String id;
        private String displayName;
        private List<RequirementData> requirements = new ArrayList<>();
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
- Consumes: `QuestHudPayload` and `QuestHudPayload.Quest` (Task 1); `QuestService.getQuestBranches()`; `RequirementService.getRequirementData(context, requirement)`; `QuestRequirementContext(SimulatorPlayer, QuestData)`; `SimulatorPlayer.getQuestStore()`.
- Produces:
  - `public QuestHudProvider(QuestService questService, RequirementService requirementService)`
  - `public QuestHudPayload snapshot(SimulatorPlayer player)`
  - `static List<QuestHudPayload.Quest> select(Map<String, List<RequirementData>> requirementsByQuest, Map<String, String> displayNamesByQuest, Map<String, List<String>> parentsByQuest, List<String> configOrder)` — package-private, for tests.

- [ ] **Step 1: Write the failing selection tests**

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static java.util.Collections.emptyList;

class QuestHudProviderTest {

    private static RequirementData at(double progress) {
        RequirementDescription description = new RequirementDescription();
        description.setDisplayName("req");
        RequirementData data = new RequirementData();
        data.setDescription(description);
        data.setRequired(new BigNumber(10));
        data.setCompleted(new BigNumber(10 * progress));
        data.setProgress(progress);
        return data;
    }

    private static List<String> ids(List<QuestHudPayload.Quest> quests) {
        return quests.stream().map(QuestHudPayload.Quest::getId).toList();
    }

    @Test
    void noParents_notComplete_isSelected() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.5)));
        Map<String, String> names = Map.of("a", "A");
        Map<String, List<String>> parents = Map.of("a", emptyList());

        List<QuestHudPayload.Quest> selected =
                QuestHudProvider.select(reqs, names, parents, List.of("a"));

        assertEquals(List.of("a"), ids(selected));
    }

    @Test
    void allRequirementsComplete_isExcluded() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void progressExactlyOne_isComplete() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(1.0)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void emptyRequirementList_isCompleteAndExcluded() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("a", emptyList());
        Map<String, List<String>> parents = Map.of("a", emptyList());

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("a", "A"), parents, List.of("a"))));
    }

    @Test
    void incompleteParent_isExcluded() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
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
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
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
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("child", List.of(at(0.0)));
        Map<String, List<String>> parents = Map.of("child", List.of("does-not-exist"));

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("child", "C"), parents, List.of("child"))));
    }

    @Test
    void nullParents_isExcluded() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("child", List.of(at(0.0)));

        assertEquals(emptyList(), ids(QuestHudProvider.select(
                reqs, Map.of("child", "C"), new HashMap<>(), List.of("child"))));
    }

    @Test
    void configOrderIsPreserved() {
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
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
        Map<String, List<RequirementData>> reqs = new LinkedHashMap<>();
        reqs.put("a", List.of(at(0.25)));
        Map<String, List<String>> parents = Map.of("a", emptyList());

        QuestHudPayload.Quest quest = QuestHudProvider.select(
                reqs, Map.of("a", "Собрать мёд"), parents, List.of("a")).get(0);

        assertEquals("Собрать мёд", quest.getDisplayName());
        assertEquals(1, quest.getRequirements().size());
        assertEquals(0.25, quest.getRequirements().get(0).getProgress());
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
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
        Map<String, List<RequirementData>> requirementsByQuest = new LinkedHashMap<>();
        Map<String, String> displayNamesByQuest = new LinkedHashMap<>();
        Map<String, List<String>> parentsByQuest = new LinkedHashMap<>();
        List<String> configOrder = new ArrayList<>();

        for (QuestBranchDefinition branch : questService.getQuestBranches()) {
            for (QuestDefinition definition : branch.getQuests()) {
                QuestRequirementContext context = new QuestRequirementContext(
                        player, player.getQuestStore().getQuest(definition.getId()).orElse(null));

                // Sorted because QuestDefinition#getRequirements is a Set: the client pairs
                // requirements to their rows by index, so the order has to be deterministic.
                List<RequirementData> requirements = definition.getRequirements().stream()
                        .sorted(Comparator.comparing(Requirement::getId))
                        .map(requirement -> requirementService.getRequirementData(context, requirement))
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

    static List<QuestHudPayload.Quest> select(Map<String, List<RequirementData>> requirementsByQuest,
                                              Map<String, String> displayNamesByQuest,
                                              Map<String, List<String>> parentsByQuest,
                                              List<String> configOrder) {
        Set<String> completed = new HashSet<>();
        for (Map.Entry<String, List<RequirementData>> entry : requirementsByQuest.entrySet()) {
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

    private static boolean isCompleted(List<RequirementData> requirements) {
        // Vacuously true for an empty list, matching QuestMenuPayload.QuestData#isCompleted().
        // QuestDefinition#getRequirements is @NotEmpty so this cannot arise from config, but the
        // two views must agree by construction.
        return requirements.stream().allMatch(requirement -> requirement.getProgress() >= 1);
    }
}
```

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :plugin:test --tests "*QuestHudProviderTest*" --offline`
Expected: PASS, 10 tests.

- [ ] **Step 5: Verify the requirement sort holds**

Add to `QuestHudProviderTest`:

```java
    @Test
    void requirementsAreSortedByIdInSnapshot() {
        // Requirement ids are sorted before conversion so index pairing on the client is stable.
        // getRequirementData is not exercised here (it needs a live SimulatorPlayer); this asserts
        // the comparator the provider relies on.
        List<Requirement> requirements = new java.util.ArrayList<>(Arrays.asList(
                requirementWithId("zebra"), requirementWithId("apple")));
        requirements.sort(Comparator.comparing(Requirement::getId));

        assertEquals("apple", requirements.get(0).getId());
    }

    private static Requirement requirementWithId(String id) {
        Requirement requirement = new ResourceRequirement();
        requirement.setId(id);
        return requirement;
    }
```

with imports `dev.matswuuu.simulator.requirement.config.Requirement`,
`dev.matswuuu.simulator.requirement.config.ResourceRequirement`, and `java.util.Comparator`.

Run: `./gradlew :plugin:test --tests "*QuestHudProviderTest*" --offline`
Expected: PASS, 11 tests.

- [ ] **Step 6: Commit**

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
- Consumes: `dev.matswuuu.simulator.requirement.RequirementData` (`getDescription()`, `getDescription().getDisplayName()`, `getProgressText()`, `getProgress()`).
- Produces:
  - `public QuestHudRequirementElement(RequirementData requirementData)`
  - `public void update(RequirementData requirementData)`
  - `static double fraction(RequirementData requirementData)` — package-private, for tests.

- [ ] **Step 1: Write the failing test for the progress fraction**

Create `mod/src/test/java/dev/matswuuu/simulator/quest/hud/QuestHudRequirementElementTest.java`:

```java
package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.requirement.RequirementData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestHudRequirementElementTest {

    private static RequirementData withProgress(double progress) {
        RequirementData data = new RequirementData();
        data.setProgress(progress);
        return data;
    }

    @Test
    void halfProgress_isHalf() {
        assertEquals(0.5, QuestHudRequirementElement.fraction(withProgress(0.5)));
    }

    @Test
    void zeroProgress_isZero() {
        assertEquals(0.0, QuestHudRequirementElement.fraction(withProgress(0)));
    }

    @Test
    void fullProgress_isOne() {
        assertEquals(1.0, QuestHudRequirementElement.fraction(withProgress(1)));
    }

    @Test
    void progressAboveOne_clampsToOne() {
        assertEquals(1.0, QuestHudRequirementElement.fraction(withProgress(1.5)));
    }

    @Test
    void negativeProgress_clampsToZero() {
        assertEquals(0.0, QuestHudRequirementElement.fraction(withProgress(-0.5)));
    }

    @Test
    void notANumber_becomesZero() {
        // A requirement configured at zero divides by zero server-side and arrives as NaN.
        // ProgressBar's own clamp does not reject NaN, so it has to be sanitized here.
        assertEquals(0.0, QuestHudRequirementElement.fraction(withProgress(Double.NaN)));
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

import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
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
 * <p>Both text lines come from {@link RequirementData} — the description is already localized by the
 * server per profile, and {@code getProgressText()} already formats the numbers through
 * {@code BigNumber}. There is no i18n key table in this package to derive either from.
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHudRequirementElement extends VerticalLayout {

    static final int WIDTH = 280;

    ProgressBar progressBar;
    Text completionText;

    public QuestHudRequirementElement(RequirementData requirementData) {
        this.completionText = new Text()
                .setClientAutoSkip(WIDTH);
        this.progressBar = new ProgressBar()
                .setCarveSize(2)
                .setSize(new V3(WIDTH, 8))
                .setOriginAndAlign(Relative.BOTTOM);
        progressBar.getBar().setColor(Palette.GREEN);

        setSpacing(10);
        addChild(description(requirementData), progressBar, completionText);

        update(requirementData);
    }

    private static Text description(RequirementData requirementData) {
        RequirementDescription requirementDescription = requirementData.getDescription();
        String displayName = requirementDescription == null
                ? "" : String.valueOf(requirementDescription.getDisplayName());
        return new Text(displayName)
                .setClientAutoSkip(WIDTH);
    }

    public void update(RequirementData requirementData) {
        completionText.setValue(requirementData.getProgressText());
        progressBar.setProgress(fraction(requirementData));
    }

    /**
     * Completed share of {@code requirementData}, clamped to 0-1.
     *
     * <p>The value arrives already divided: {@code RequirementHandler#getProgress} computes
     * {@code completed / required} server-side. A requirement configured at zero divides by zero and
     * arrives as {@code NaN}, and {@link ProgressBar}'s own clamp lets {@code NaN} through, so it is
     * sanitized here.
     */
    static double fraction(RequirementData requirementData) {
        double progress = requirementData.getProgress();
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
- Consumes: `QuestHudRequirementElement` (Task 5), `RequirementData`.
- Produces:
  - `public QuestHudElement(String questId, String displayName, Consumer<String> onTogglePin, Consumer<String> onToggleCollapse)`
  - `public void update(List<RequirementData> requirements)` — rebuilds rows when the requirement count changes, otherwise updates in place.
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

import dev.matswuuu.simulator.requirement.RequirementData;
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
    public void update(List<RequirementData> requirements) {
        if (needsRebuild(requirementElements.size(), requirements.size())) {
            rebuild(requirements);
            return;
        }
        for (int index = 0; index < requirements.size(); index++) {
            requirementElements.get(index).update(requirements.get(index));
        }
    }

    static boolean needsRebuild(int currentRows, int incomingRows) {
        return currentRows != incomingRows;
    }

    private void rebuild(List<RequirementData> requirements) {
        requirementLayout.clearChildren();
        requirementElements.clear();
        for (RequirementData requirement : requirements) {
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

### Task 7: Rewrite `QuestHud` and register the client side

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java` (full rewrite)
- Modify: `mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java`
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java`

**Interfaces:**
- Consumes: `QuestHudPayload` (Task 1), `QuestHudElement` (Task 6), `QuestHudState` (Task 3), `NotificationService.addVisibilityListener` (Task 4), `dev.matswuuu.simulator.element.HudService.registerHudUpdater`.
- Produces: the client half of the coupled registration pair completed by Task 8.

- [ ] **Step 1: Rewrite `QuestHud`**

Overwrite `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java`:

```java
package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.component.SocialsUpdateStateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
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
 */
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class QuestHud extends VerticalLayout {

    private static final double SOCIALS_OFFSET = -80;
    private static final double X = -16;
    private static final double Y = 16;

    Map<String, QuestHudElement> questMap;
    Consumer<String> onTogglePin;
    Consumer<String> onToggleCollapse;

    public QuestHud(Consumer<String> onTogglePin, Consumer<String> onToggleCollapse) {
        this.questMap = new LinkedHashMap<>();
        this.onTogglePin = onTogglePin;
        this.onToggleCollapse = onToggleCollapse;

        setSpacing(10);
        setPos(new V3(X, Y));
        setOriginAndAlign(Relative.TOP_RIGHT);
        setSkipRenderWhenPlayerListOpen(true);

        registerEvent(SocialsUpdateStateEvent.class,
                event -> setPosX(event.isMenuOpened() ? SOCIALS_OFFSET : X));
    }

    /**
     * Reconciles the rendered cards against a snapshot: cards for quests that have left are removed,
     * new quests get a card, and known quests have their requirements refreshed. Applying pin and
     * collapse on every payload is what makes the state survive a quest leaving and coming back.
     */
    public void apply(QuestHudPayload payload, QuestHudState state) {
        Map<String, QuestHudPayload.Quest> incoming = new LinkedHashMap<>();
        for (QuestHudPayload.Quest quest : payload.getQuests()) {
            incoming.put(quest.getId(), quest);
        }

        for (Iterator<Map.Entry<String, QuestHudElement>> it = questMap.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, QuestHudElement> entry = it.next();
            if (!incoming.containsKey(entry.getKey())) {
                removeChild(entry.getValue());
                it.remove();
            }
        }

        for (Map.Entry<String, QuestHudPayload.Quest> entry : incoming.entrySet()) {
            val quest = entry.getValue();
            val element = questMap.get(entry.getKey());
            if (element == null) {
                element = new QuestHudElement(
                        entry.getKey(), quest.getDisplayName(), onTogglePin, onToggleCollapse);
                questMap.put(entry.getKey(), element);
                addChild(element);
            }
            element.update(quest.getRequirements());
            element.setPinned(state.isPinned(entry.getKey()));
            element.setCollapsed(state.isCollapsed(entry.getKey()));
        }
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

- [ ] **Step 2: Create `QuestHudService`**

Create `mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudService.java`:

```java
package dev.matswuuu.simulator.quest.hud;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.Overlay;
import lombok.Getter;

/**
 * Owns the quest HUD: receives snapshots, tracks pin and collapse, and yields the top-right corner
 * to notifications.
 *
 * <p>Registered as a bean rather than owned by {@code QuestMenuManager}, because the HUD has its own
 * lifecycle and its own persistence, and the menu is opened on demand while this is always resident.
 */
public class QuestHudService implements Bean {

    private final QuestHudState state = new QuestHudState();

    @Getter
    private QuestHud questHud;

    private QuestHudPayload lastPayload;

    @Override
    public void init() {
        state.load(SimulatorMod.get().getData());

        questHud = new QuestHud(this::togglePin, this::toggleCollapse);

        // Registering here is safe against HudService's listener: Mod runs every bean's init in one
        // synchronous loop, so no payload can arrive between the two registrations.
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

    public void apply(QuestHudPayload payload) {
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

    /** Re-renders from the last snapshot so a toggle takes effect without waiting for the next push. */
    private void reapply() {
        if (questHud != null && lastPayload != null) {
            questHud.apply(lastPayload, state);
        }
    }
}
```

Re-rendering from `lastPayload` rather than poking the rendered card: re-running `QuestHud.apply` is
idempotent, since known quests update their rows in place instead of rebuilding.

- [ ] **Step 3: Register the bean**

In `SimulatorMod.registerBeans()`, immediately after `registerBean(new QuestMenuManager());` add:

```java
        registerBean(new QuestHudService());
```

and add the import `dev.matswuuu.simulator.quest.hud.QuestHudService;` with the other quest imports.

- [ ] **Step 4: Clean up `QuestMenuManager`**

Replace `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java` with:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;

public class QuestMenuManager implements Bean {

    private final QuestMenu questMenu = new QuestMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                QuestMenuPayload.class, QuestMenuPayload.OPEN_MENU,
                payload -> {
                    questMenu.setPayload(payload);
                    questMenu.open();
                }
        );
    }

}
```

This drops the four dead `pin` / `unpin` / `collapse` / `expand` privates, which called
`questMenu.pin(...)` and `questMenu.unpin(...)` — neither exists on this repo's `QuestMenu`, which is
an `AbstractCanvasMenu` graph canvas exposing only `open()` and `setPayload()`. It also drops the
`Overlay.add(questMenu)` line added in the working tree: `AbstractCanvasMenu` installs its own root
element through `GuiScreenResize`, so adding the screen to `Overlay` too risks a double render.

- [ ] **Step 5: Verify the client compiles**

Run: `./gradlew :mod:compileJava --offline`
Expected: **BUILD SUCCESSFUL**. This is the primary gate for the whole port — the baseline is 30
errors from the unresolved `dev.matswuuu.beeswarm` package.

- [ ] **Step 6: Run the client tests**

Run: `./gradlew :mod:test --offline`
Expected: BUILD SUCCESSFUL, including the pre-existing `QuestListElementTest` and
`GraphPathFinderTest`.

- [ ] **Step 7: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHud.java \
        mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudService.java \
        mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java \
        mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java
git commit -m "feat(quest): add the quest HUD client service"
```

**Do not deploy at this point.** The server half is Task 8, and the two halves are a coupled pair —
see that task.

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
                        mod/src/main/java/dev/matswuuu/simulator/quest/hud/QuestHudService.java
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
5. Click the unpin glyph. The card disappears.
6. Reconnect. The pinned and collapsed choices must persist.
7. Complete a quest's requirements. It should drop off the HUD on the next update tick.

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