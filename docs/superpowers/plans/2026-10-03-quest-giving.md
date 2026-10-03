# Quest Giving Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player left-clicks an available quest node in the quest menu, the server validates availability and hands them the quest, and the quest HUD becomes a view of the quests they actually hold.

**Architecture:** One authoritative check — `QuestService.claim` — decides whether a quest can be taken, and returns a `ClaimResult` enum rather than messaging the player, so the whole rejection matrix is unit-testable without a Bukkit server. The client sends a `QuestClaimPayload` on a click-versus-pan gesture, and the server answers by re-pushing `QuestMenuPayload` for the same branch. A new `accepted` flag on the payload lets the client tell an accepted quest from an available one, which is what makes an accepted quest render as `PARTIAL`.

**Tech Stack:** Java 25 (`plugin`), Java 8 (`commons`, `mod`), Gradle 9 multi-module, JUnit 5.10.2, Lombok, Gson, Wada/EngineX, Bukkit.

**Spec:** `docs/superpowers/specs/2026-10-03-quest-giving-design.md` — the plan argues from the spec, so the spec travels with it; executors read both.

## Global Constraints

- `commons` and `mod` are **Java 8**. No `var`, no `List.of`/`Map.of`, no records, no text blocks, no switch expressions, no `Math.clamp`. `plugin` is Java 25 and may use all of them.
- `commons` must stay free of Bukkit, Wada, EngineX and persistence code. Cross-boundary DTOs live in `commons`.
- No dependency from a `plugin` module to a `mod` module, or the reverse.
- Logging uses Lombok `@Slf4j`. Never construct a logger by hand.
- Log message format: `sentence ending in a period. arg1={}, camelCaseKey={}`. Keys are camelCase.
- Naming: `*Service` for domain services, `*Definition` for config objects, `*Payload` for message DTOs, `*Listener` for message listeners, `*Document` for persistence shapes.
- Client code must never be authoritative for game state. The server decides; the client renders and sends intent.
- Comment the *why*, not the *what*. This codebase's existing comments explain non-obvious constraints and cite the failure they prevent — match that density. Do not write comments that restate the line below them.
- Tests use JUnit 5 (`org.junit.jupiter`). Assert with `assertEquals`/`assertTrue`/`assertFalse`/`assertNull`, always with a message string.
- Non-ASCII literals in test sources must be written as `\uXXXX` escapes: the root build passes no `-encoding`, so a literal would depend on the JVM charset. `QuestHudPayloadTest` sets the precedent.

## File Structure

**Created:**
- `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestTestFixture.java` — shared scaffolding: anonymous `ConfigSupplier`, a `SimulatorPlayer` subclass that never touches Bukkit, and a test `Requirement` plus handler.
- `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceClaimTest.java` — the `ClaimResult` matrix.
- `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java` — ordering and payload-equality guarantees.
- `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestStoreDocumentTest.java` — document round trip.
- `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListenerTest.java` — progress lands under the requirement id.
- `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceNormalizeTest.java` — `normalizeQuests` repopulates requirements and rewards.
- `commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayloadTest.java` — the `accepted` flag on the wire.

**Modified:**
- `plugin/build.gradle.kts` — exclude the test fixture from JUnit discovery (see the note below).
- `commons/.../quest/payload/QuestMenuPayload.java` — `QuestData.accepted`.
- `plugin/.../quest/QuestService.java` — `claim`, `ClaimResult`, `isCompleted`, `isBranchAvailable`, shared `applyDefinition`; drops the dead `rewardService` parameter.
- `plugin/.../quest/QuestMenu.java` — delegates the branch gate to `QuestService`; sets `accepted` in `toQuestData`.
- `plugin/.../quest/QuestHudProvider.java` — store-driven `snapshot`.
- `plugin/.../quest/listener/ClaimQuestPayloadListener.java` — switches on `ClaimResult`.
- `plugin/.../quest/QuestRequirementDelegateListener.java` — keys progress by requirement id.
- `plugin/.../quest/persistent/PlayerQuestStoreDocument.java` — real `from`/`to`.
- `plugin/.../player/SimulatorPlayerInitializer.java` — calls `normalizeQuests`; new constructor parameter.
- `plugin/.../SimulatorModule.java` — drops `rewardService` from the `QuestService` construction.
- `mod/.../quest/QuestMenu.java` — release handler, branch id field, `stateOf` table.
- `mod/.../quest/QuestListElement.java` — accepted glyph.
- `mod/src/test/.../quest/QuestListElementTest.java` — extended with `resolveStates` cases.

**Deliberately untouched:** `plugin/.../quest/persistent/QuestDocument.java` (already converts `id` and `requirementsProgress` both ways), `commons/.../quest/payload/QuestClaimPayload.java` (the wire contract and channel string already exist and are registered), `SimulatorPlayerDocument` (already calls `PlayerQuestStoreDocument.to`).

## Notes the executors need

- `plugin/src/test` was emptied on purpose by `6035e59`, then five suites were re-added by `cd4a41b` and removed again by `4aeb005`. The **test source set is still fully wired** — `plugin/build.gradle.kts` keeps JUnit 5.10.2, `useJUnitPlatform()` and the log4j test deps. Adding a suite needs no build change.
- `RequirementService` has a public no-arg constructor and `registerHandler` clears its lookup cache on every registration. `handlers` is a `HashSet` and `findFirst()` over it is not stable, so **register exactly one handler that matches any given (context, requirement) pair per test**. Use a fresh `RequirementService` per test rather than re-registering to change behaviour.
- `RequirementService.getRequired(RequirementContext, Requirement)` is public and returns the target without dividing, which is what makes a safe pre-check possible in `isCompleted`.
- `SimulatorPlayer`'s constructor calls `createInventory()` and `createSettings()`, so a test subclass must answer both; `claim` never reads either field afterwards.
- `QuestConfig.setBranches` populates a private `questCache` that `getQuestDefinition` reads. A test that constructs `QuestConfig` must go through `setBranches`, not `addBranches`, or `getQuestDefinition` returns null for everything.
- **JUnit discovery needs Bukkit that the test classpath does not have.** Gradle offers every class in the test output to JUnit, nested ones included, and JUnit reflects over a candidate's whole method list before deciding it holds no tests. For a `SimulatorPlayer` subclass that resolves `SimulatorPlayer#getPlayer`, whose `org.bukkit` return type only the server supplies — and `bukkit` is `compileOnlyApi` here. Discovery then aborts for the *entire* suite with `TestEngine with ID 'junit-jupiter' failed to discover tests` and zero tests reported. Hence `exclude("**/QuestTestFixture*")` on the `test` task. Verified both ways: with the line, 15/15 pass; without it, nothing runs at all. Any future test class that subclasses a Bukkit-referencing type needs the same exclusion. The stale comment in `plugin/build.gradle.kts` about `ru.cristalix.core:bukkit-api` bundling an old jackson-annotation is still accurate as a reason to avoid that artifact, but note that artifact contains no `org/bukkit/*` classes at all, so it is not an alternative here.
- **Never register two handlers for one (context, requirement) pair in a single test.** `RequirementService#findHandler` resolves with `findFirst()` over a `HashSet`, which is unordered — so a test that registers a "met" handler and then an "unmet" handler for the same pair fails nondeterministically. Split it into two tests.
- `AbstractV3.distance(AbstractV3)` exists, inherited by `V3`. `V3` itself has no `distance`, so call it on a `V3` reference and it resolves to the inherited method.
- `NotificationService.fail(SimulatorPlayer, String, Object...)` is **static** — usable from the listener with no new constructor dependency. It queues the message as pending when the player is offline.

---

### Task 1: The `accepted` flag on the quest menu payload

**Files:**
- Modify: `commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayload.java` (the `QuestData` class, currently lines 49-67)
- Test: `commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayloadTest.java` (create)

**Interfaces:**
- Consumes: nothing. This is the wire contract every later task depends on.
- Produces: `QuestMenuPayload.QuestData#isAccepted()` / `#setAccepted(boolean)`, and a 7-argument constructor `QuestData(String id, String displayName, List<RequirementData> requirements, List<Reward> rewards, List<String> parents, GraphNodeSettings nodeSettings, boolean accepted)`. This task also produces the flag's only call site, in `plugin`'s `QuestMenu.toQuestData` — see Step 4. The mod reads it (Task 8).

- [ ] **Step 1: Write the failing test**

Create `commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayloadTest.java`:

```java
package dev.matswuuu.simulator.quest.payload;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestMenuPayloadTest {

    private static final Gson GSON = new GsonBuilder().create();

    private static QuestMenuPayload.QuestData quest(boolean accepted) {
        return new QuestMenuPayload.QuestData("honey-1", "Honey", Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(), null, accepted);
    }

    @Test
    void roundTrip_preservesAccepted() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson(GSON.toJson(quest(true)), QuestMenuPayload.QuestData.class);

        assertTrue(decoded.isAccepted(), "the accepted flag must survive the round trip");
    }

    @Test
    void roundTrip_preservesNotAccepted() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson(GSON.toJson(quest(false)), QuestMenuPayload.QuestData.class);

        assertFalse(decoded.isAccepted(), "an unaccepted quest must not decode as accepted");
    }

    /**
     * Pins the documented Gson behaviour rather than our preference: a payload from a server that
     * predates this field has no {@code accepted} key, and it has to decode as "not accepted" — so
     * no node reads as PARTIAL and every quest falls back to the parent-availability rule, rather
     * than the client failing to render the menu at all.
     */
    @Test
    void absentAccepted_decodesToFalseRatherThanFailing() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson("{\"id\":\"honey-1\"}", QuestMenuPayload.QuestData.class);

        assertFalse(decoded.isAccepted(), "a payload without the key must read as not accepted");
    }

    /**
     * Pins the wire key itself, not just that encode and decode agree: Gson uses the field name on
     * both sides, so a rename would still round-trip. The client decodes this key by name, and
     * {@code QuestHudPayloadTest} establishes the idiom.
     */
    @Test
    void serializedShape_namesTheWireKeyAccepted() {
        String json = GSON.toJson(quest(true));

        assertTrue(json.contains("\"accepted\""), "the wire must carry the key `accepted`: " + json);
    }

    /**
     * {@code isCompleted()} never reads {@code accepted}, so this pins the vacuous case on its own
     * terms: an empty requirement list satisfies every requirement. Task 8's client mapping depends
     * on it, because it checks completion before acceptance.
     */
    @Test
    void acceptedQuestWithNoRequirements_isCompleted() {
        assertTrue(quest(true).isCompleted(),
                "an accepted quest with no requirements satisfies every requirement vacuously");
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :commons:test --tests '*QuestMenuPayloadTest*'`

Expected: compilation failure — `QuestData` has no 7-argument constructor and no `isAccepted`.

- [ ] **Step 3: Add the field**

In `commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayload.java`, add one field to `QuestData` after `nodeSettings`:

```java
        private GraphNodeSettings nodeSettings;

        /**
         * Whether the player has taken this quest, resolved server-side from their
         * {@code PlayerQuestStore}.
         *
         * <p>Absent from a payload written before this field existed, and Gson decodes a missing key
         * to {@code false} rather than failing, so an older server's payload reads as "nothing
         * accepted": no node renders as PARTIAL and every quest falls back to the parent-availability
         * rule.
         */
        private boolean accepted;
```

- [ ] **Step 4: Produce the field at its one call site**

`QuestMenuPayload.QuestData` is `@AllArgsConstructor`, so adding a field changes its arity, and
`plugin/.../quest/QuestMenu.java:162` is the only construction site in the repository. It moves in
the same commit as the field — leaving it for a later task would mean this commit does not compile,
and a commit that does not build is not a reviewable unit.

In `toQuestData`, change the returned `new QuestMenuPayload.QuestData(...)` from six arguments to
seven:

```java
        return new QuestMenuPayload.QuestData(
                questDefinition.getId(),
                questDefinition.getDisplayName(),
                requirements,
                rewards,
                questDefinition.getParents(),
                toNodeSettings(questDefinition.getNodeSettings()),
                // The store was already read above for the requirement context, so this costs one
                // isPresent(). The client needs it: without it an accepted, unfinished quest still
                // reads as AVAILABLE and offers a second click that the server refuses.
                questData != null
        );
```

`questData` is the local already assigned from `questStore.getQuest(questDefinition.getId())` at the
top of the method — do not add a second lookup.

- [ ] **Step 5: Run the test to verify it passes**

Run: `./gradlew :commons:test --tests '*QuestMenuPayloadTest*'`

Expected: PASS, 4 tests.

- [ ] **Step 6: Verify the plugin still compiles**

Run: `./gradlew :plugin:compileJava`

Expected: BUILD SUCCESSFUL. This is the step that fails if Step 4 was skipped.

- [ ] **Step 7: Commit**

```bash
git add commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayload.java commons/src/test/java/dev/matswuuu/simulator/quest/payload/QuestMenuPayloadTest.java plugin/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java
git commit -m "feat(quest): carry whether the player accepted a quest on the menu payload"
```

---

### Task 2: `QuestService.claim` and the shared definition copy

**Files:**
- Create: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestTestFixture.java`
- Create: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceClaimTest.java`
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestService.java`
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java` (replace the private `isBranchAvailable` with a delegation)
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java` (line 660, the `new QuestService(...)` call)

**Interfaces:**
- Consumes: `RequirementService()`, `RequirementService#registerHandler(RequirementHandler)`, `RequirementService#getRequired(RequirementContext, Requirement)`, `RequirementService#getRequirementData(RequirementContext, Requirement)`, `RequirementService#areRequirementsCompleted(HasRequirements, RequirementContext)`, `PlayerQuestStore#getQuest(String)`, `PlayerQuestStore#getQuests()`, `QuestDefinition`, `QuestBranchDefinition#getQuests()`.
- Produces:
  - `QuestService(RequirementService requirementService, ConfigSupplier<QuestConfig> questConfig)` — **the `RewardService` parameter is gone.**
  - `QuestService.ClaimResult` — nested enum: `ACCEPTED`, `UNKNOWN_BRANCH`, `BRANCH_LOCKED`, `NOT_IN_BRANCH`, `ALREADY_ACCEPTED`, `PARENT_INCOMPLETE`.
  - `QuestService#claim(SimulatorPlayer, String branchId, String questId) -> ClaimResult`
  - `QuestService#isCompleted(SimulatorPlayer, QuestData) -> boolean`
  - `QuestService#isBranchAvailable(SimulatorPlayer, QuestBranchDefinition) -> boolean`
  - `QuestTestFixture#config(QuestConfig) -> ConfigSupplier<QuestConfig>`, `QuestTestFixture#handler(BigNumber required, BigNumber completed) -> RequirementHandler<PlayerRequirementContext, QuestTestFixture.TestRequirement>`, `QuestTestFixture#throwingHandler() -> RequirementHandler<PlayerRequirementContext, QuestTestFixture.TestRequirement>`, `QuestTestFixture.TestPlayer` (constructor takes `UUID`).

- [ ] **Step 1: Write the shared test fixture**

Create `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestTestFixture.java`:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Scaffolding shared by the quest service suites.
 *
 * <p>The quest code under test reads config, a requirement handler and the player's quest store,
 * and nothing else. None of those three need a running server, which is the whole reason
 * {@link QuestService#claim} returns a result instead of messaging the player itself.
 */
final class QuestTestFixture {

    private QuestTestFixture() {
    }

    /**
     * {@code ConfigSupplier} is not a functional interface — it declares {@code get()} and
     * {@code onReload(Consumer, Consumer)} — so a test fixture cannot be a lambda and has to
     * implement both. Nothing here reloads, so the callback pair is ignored.
     */
    static ConfigSupplier<QuestConfig> config(QuestConfig value) {
        return new ConfigSupplier<QuestConfig>() {
            @Override
            public QuestConfig get() {
                return value;
            }

            @Override
            public void onReload(Consumer<QuestConfig> before, Consumer<QuestConfig> after) {
            }
        };
    }

    /**
     * A requirement type no production handler claims, so the only handler that can resolve it is
     * the one a test registers. {@code Requirement} is abstract and carries nothing but an id.
     */
    static final class TestRequirement extends Requirement {
    }

    /**
     * Answers a fixed completed/target pair, so a test drives requirement progress by choosing
     * numbers rather than by standing up player state.
     *
     * <p>The type arguments are written out rather than inferred: {@code supports} reflects over
     * {@code getGenericInterfaces()} to find them, and an explicit form is what makes that lookup
     * unambiguous.
     */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> handler(BigNumber required,
                                                                              BigNumber completed) {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                return required;
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                return completed;
            }
        };
    }

    /**
     * A handler that fails the way a mis-typed gate does. {@code RequirementService#findHandler}
     * throws {@code IllegalStateException} for an unresolvable pair, and
     * {@link QuestService#isBranchAvailable} has to turn that into a locked branch rather than let
     * it escape.
     */
    static RequirementHandler<PlayerRequirementContext, TestRequirement> throwingHandler() {
        return new RequirementHandler<PlayerRequirementContext, TestRequirement>() {
            @Override
            public BigNumber getRequired(TestRequirement requirement) {
                throw new IllegalStateException("no handler for this context");
            }

            @Override
            public BigNumber getCompleted(PlayerRequirementContext context, TestRequirement requirement) {
                throw new IllegalStateException("no handler for this context");
            }
        };
    }

    /**
     * The three abstract members are never read by the code under test, but
     * {@code SimulatorPlayer}'s constructor calls two of them, so they have to answer something.
     * {@code null} is safe: the quest paths touch {@code getQuestStore()} and nothing else on the
     * player, and {@code getPlayer()} — the one member that reaches for Bukkit — is never called.
     */
    static final class TestPlayer extends SimulatorPlayer {

        TestPlayer(UUID id) {
            super(id);
        }

        @Override
        public SimulatorPlayerInventory createInventory() {
            return null;
        }

        @Override
        public SimulatorPlayerSettings createSettings() {
            return null;
        }

        @Override
        public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
            return null;
        }
    }
}
```

- [ ] **Step 2: Write the failing claim test**

Create `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceClaimTest.java`:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.QuestService.ClaimResult;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.requirement.RequirementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestServiceClaimTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    private RequirementService requirementService;
    private QuestTestFixture.TestPlayer player;
    private QuestService questService;
    private QuestBranchDefinition branch;
    private QuestDefinition root;
    private QuestDefinition child;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        player = new QuestTestFixture.TestPlayer(PLAYER_ID);

        root = new QuestDefinition();
        root.setId("root");
        root.setDisplayName("Root");
        root.setParents(Collections.emptyList());
        // QuestDefinition#requirements and #rewards carry @NotEmpty but no initialiser, and a
        // hand-built definition never passes through the config loader's validator, so both are null
        // here in a way a loaded config never is. applyDefinition streams requirements and assigns
        // rewards, so leaving them null would fail every successful-claim test on a field the test
        // forgot rather than on anything the test is asserting.
        root.setRequirements(Collections.emptySet());
        root.setRewards(Collections.emptyList());

        child = new QuestDefinition();
        child.setId("child");
        child.setDisplayName("Child");
        child.setParents(List.of("root"));
        child.setRequirements(Collections.emptySet());
        child.setRewards(Collections.emptyList());

        branch = new QuestBranchDefinition();
        branch.setId("main");
        branch.setDisplayName("Main");
        branch.setQuests(List.of(root, child));

        QuestConfig config = new QuestConfig();
        // setBranches, not addBranches: it is what fills the private cache getQuestDefinition reads.
        config.setBranches(List.of(branch));

        questService = new QuestService(requirementService, QuestTestFixture.config(config));
    }

    private void completeRequirements() {
        requirementService.registerHandler(QuestTestFixture.handler(new BigNumber(10), new BigNumber(10)));
    }

    private void incompleteRequirements() {
        requirementService.registerHandler(QuestTestFixture.handler(new BigNumber(10), BigNumber.ZERO));
    }

    @Test
    void accepts_aQuestWithNoParents() {
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a parentless quest in an open branch is always available");
    }

    @Test
    void accepts_storesRequirementsAndRewards() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        root.setRequirements(Set.of(requirement));
        // Reward is abstract, so a test needs a concrete type. StatReward needs a Stat for
        // isAncestorTo, which nothing here calls, so it is constructed bare.
        StatReward reward = new StatReward();
        root.setRewards(List.of(reward));

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a parentless quest must be accepted");

        QuestData stored = player.getQuestStore().getQuest("root").orElseThrow();
        assertEquals("root", stored.getId(), "the stored quest must carry its id");
        // QuestData#getRequirements returns a Set<Requirement>: it narrows its own id-keyed map to
        // satisfy HasRequirements, so this is a contains on the set, not a containsKey on the map.
        assertTrue(stored.getRequirements().contains(requirement),
                "the definition's requirements must be copied onto the stored quest, found: "
                        + stored.getRequirements());
        assertEquals(List.of(reward), stored.getRewards(),
                "the definition's rewards must be copied onto the stored quest");
    }

    @Test
    void rejects_anUnknownBranch() {
        assertEquals(ClaimResult.UNKNOWN_BRANCH, questService.claim(player, "nope", "root"),
                "a branch id that resolves to nothing must be rejected");
    }

    @Test
    void rejects_aNullBranch() {
        assertEquals(ClaimResult.UNKNOWN_BRANCH, questService.claim(player, null, "root"),
                "a null branch id must be rejected rather than dereferenced");
    }

    @Test
    void rejects_aBranchWhoseGateIsNotMet() {
        QuestTestFixture.TestRequirement gate = new QuestTestFixture.TestRequirement();
        gate.setId("gate");
        branch.setRequirements(Set.of(gate));
        incompleteRequirements();

        assertEquals(ClaimResult.BRANCH_LOCKED, questService.claim(player, "main", "root"),
                "a branch gated on an unmet requirement must be locked");
    }

    @Test
    void accepts_aBranchWithNoRequirements() {
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "a branch without a gate is open to everyone");
    }

    @Test
    void locks_theBranchWhenTheGateCannotBeResolved() {
        QuestTestFixture.TestRequirement gate = new QuestTestFixture.TestRequirement();
        gate.setId("gate");
        branch.setRequirements(Set.of(gate));
        requirementService.registerHandler(QuestTestFixture.throwingHandler());

        assertEquals(ClaimResult.BRANCH_LOCKED, questService.claim(player, "main", "root"),
                "an unresolvable gate must lock the branch, not propagate out of the listener");
    }

    @Test
    void rejects_aQuestThatBelongsToAnotherBranch() {
        QuestDefinition other = new QuestDefinition();
        other.setId("other-only");
        other.setDisplayName("Other");
        QuestBranchDefinition elsewhere = new QuestBranchDefinition();
        elsewhere.setId("side");
        elsewhere.setDisplayName("Side");
        elsewhere.setQuests(List.of(other));

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch, elsewhere));
        questService = new QuestService(requirementService, QuestTestFixture.config(config));

        assertEquals(ClaimResult.NOT_IN_BRANCH, questService.claim(player, "main", "other-only"),
                "a quest id from a different branch must not be claimable through this one");
    }

    @Test
    void rejects_aQuestThePlayerAlreadyHolds() {
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"), "first claim");
        assertEquals(ClaimResult.ALREADY_ACCEPTED, questService.claim(player, "main", "root"),
                "a second claim on the same quest must be rejected");
    }

    @Test
    void rejects_aChildWhoseParentIsAcceptedButUnfinished() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        root.setRequirements(Set.of(requirement));
        incompleteRequirements();

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"), "accept the parent");
        assertEquals(ClaimResult.PARENT_INCOMPLETE, questService.claim(player, "main", "child"),
                "an accepted but unfinished parent must not unlock its child");
    }

    @Test
    void rejects_aChildWhoseParentIdDangles() {
        assertEquals(ClaimResult.PARENT_INCOMPLETE, questService.claim(player, "main", "child"),
                "a parent id that is in nobody's store must read as unsatisfied");
    }

    /**
     * The parent has to be in the store before the child can be claimed: {@code areParentsCompleted}
     * looks the parent up there, so a quest that was never taken is unsatisfied however complete its
     * requirements look in the config.
     */
    @Test
    void accepts_aChildWhoseParentIsComplete() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        root.setRequirements(Set.of(requirement));
        completeRequirements();

        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "root"),
                "the parent must itself be claimable first");
        assertEquals(ClaimResult.ACCEPTED, questService.claim(player, "main", "child"),
                "a completed parent in the store must unlock its child");
    }

    /**
     * Split in two on purpose. Registering both handlers in one test would put two matches on one
     * (context, requirement) pair, and {@code RequirementService#findHandler} resolves that with
     * {@code findFirst()} over a {@code HashSet} — unordered, and therefore flaky rather than reliably
     * wrong. One handler per test is the only way to make the answer deterministic.
     */
    private QuestData questRequiring(String requirementId) {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(requirementId);
        QuestData quest = new QuestData();
        quest.setId("q");
        quest.setRequirements(Collections.singletonMap(requirementId, requirement));
        return quest;
    }

    @Test
    void isCompleted_isTrueWhenEveryRequirementIsMet() {
        completeRequirements();

        assertTrue(questService.isCompleted(player, questRequiring("gather-honey")),
                "every requirement met means complete");
    }

    @Test
    void isCompleted_isFalseWhenARequirementIsUnmet() {
        incompleteRequirements();

        assertFalse(questService.isCompleted(player, questRequiring("gather-honey")),
                "an unmet requirement means incomplete");
    }

    @Test
    void isCompleted_isVacuouslyTrueForAQuestWithNoRequirements() {
        QuestData quest = new QuestData();
        quest.setId("q");

        assertTrue(questService.isCompleted(player, quest),
                "a quest with no requirements satisfies every requirement vacuously");
    }
}
```

- [ ] **Step 3: Exclude the fixture from test discovery**

`plugin/build.gradle.kts`, in the existing `tasks { test { ... } }` block, add one line after `useJUnitPlatform()`:

```kotlin
        // Gradle offers every class in the test output to JUnit, nested ones included, and JUnit
        // reflects over a candidate's entire method list before deciding it holds no tests. For
        // QuestTestFixture$TestPlayer that resolves SimulatorPlayer#getPlayer, whose org.bukkit return
        // type only the server supplies, so discovery aborts for the whole suite with a
        // NoClassDefFoundError. Scaffolding is not a test class, so it is excluded rather than
        // dragging the 62 MB server jar onto the test classpath. Nothing the quest suites exercise
        // calls getPlayer(), so execution itself needs no Bukkit. A top-level SimulatorPlayer
        // subclass would need the same exclusion.
        exclude("**/QuestTestFixture*")
```

Verified: with this line removed, `:plugin:test` fails with `TestEngine with ID 'junit-jupiter' failed to discover tests` and reports nothing at all, because discovery aborts before any test runs.

- [ ] **Step 4: Run the test to verify it fails**

Run: `./gradlew :plugin:test --tests '*QuestServiceClaimTest*'`

Expected: compilation failure — `QuestService` has no `claim`, no `isCompleted`, and still requires a `RewardService`.

- [ ] **Step 5: Rewrite `QuestService`**

Replace `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestService.java` in full:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.config.QuestMenuSettings;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public class QuestService {

    /**
     * Why a claim did or did not hand the player the quest.
     *
     * <p>"Claim" here means <em>take</em> the quest, not collect its reward: reward claiming is a
     * separate concern that this does not implement.
     *
     * <p>A result rather than a boolean, so a caller can tell the player which rule refused them and
     * a test can assert which rule fired. Every value other than {@link #ACCEPTED} is also logged.
     */
    public enum ClaimResult {
        ACCEPTED,
        UNKNOWN_BRANCH,
        BRANCH_LOCKED,
        NOT_IN_BRANCH,
        ALREADY_ACCEPTED,
        PARENT_INCOMPLETE
    }

    private final RequirementService requirementService;
    private final ConfigSupplier<QuestConfig> questConfig;

    public QuestService(RequirementService requirementService,
                        ConfigSupplier<QuestConfig> questConfig) {
        this.questConfig = questConfig;
        this.requirementService = requirementService;
    }

    /**
     * Hands the player the quest, if they are allowed it.
     *
     * <p>This is the one place that decides whether a quest can be taken. The quest menu and the
     * quest HUD read the same config and the same store, and a client can write to the channel this
     * is reached from, so a check that lived in a listener or a UI would be one a crafted payload
     * could walk around.
     *
     * <p>Order matters and reads as the rules a player already knows: the branch has to exist, then
     * be unlocked, then declare the quest, then the player must not already hold it, then every
     * parent must be finished.
     */
    public ClaimResult claim(SimulatorPlayer simulatorPlayer, String branchId, String questId) {
        Optional<QuestBranchDefinition> branch = getQuestBranchDefinition(branchId);
        if (branch.isEmpty()) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.UNKNOWN_BRANCH);
        }
        QuestBranchDefinition branchDefinition = branch.get();

        if (!isBranchAvailable(simulatorPlayer, branchDefinition)) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.BRANCH_LOCKED);
        }

        // Scoped to the branch on purpose: a quest id that resolves somewhere in the config is not
        // enough, because that somewhere may be a branch this player cannot reach.
        Optional<QuestDefinition> quest = branchDefinition.getQuests().stream()
                .filter(definition -> Objects.equals(definition.getId(), questId))
                .findFirst();
        if (quest.isEmpty()) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.NOT_IN_BRANCH);
        }
        QuestDefinition questDefinition = quest.get();

        PlayerQuestStore store = simulatorPlayer.getQuestStore();
        if (store.getQuest(questId).isPresent()) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.ALREADY_ACCEPTED);
        }

        if (!areParentsCompleted(simulatorPlayer, questDefinition)) {
            return reject(simulatorPlayer, branchId, questId, ClaimResult.PARENT_INCOMPLETE);
        }

        QuestData questData = new QuestData();
        questData.setId(questDefinition.getId());
        applyDefinition(questData, questDefinition);
        store.getQuests().put(questId, questData);
        return ClaimResult.ACCEPTED;
    }

    /**
     * Whether every requirement of a held quest is met.
     *
     * <p>A requirement with no target to measure against counts as unmet rather than as an error.
     * The target carries {@code @NotNull} but no {@code @Positive}, and
     * {@code RequirementHandler#getProgress} is {@code completed.divide(required)} — which throws
     * {@code ArithmeticException} on a zero divisor and dereferences a null outright. Validation
     * rejects the absent target but not the zero one, so the target is read and checked before any
     * progress is resolved rather than after.
     */
    public boolean isCompleted(SimulatorPlayer simulatorPlayer, QuestData quest) {
        QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, quest);
        for (Requirement requirement : quest.getRequirements()) {
            BigNumber required = requirementService.getRequired(context, requirement);
            if (required == null || required.toDouble() == 0) {
                continue;
            }
            RequirementData data = requirementService.getRequirementData(context, requirement);
            if (data.getProgress() < 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the player may open the branch, resolved from the requirements the branch itself
     * declares rather than from the state of the quests in it. A branch without requirements is
     * open to everyone, which is what every config written before this field existed gets.
     *
     * <p>The gate is a live read of player state, not a latch, because a branch has nowhere to
     * record progress of its own. That makes the answer only as stable as the requirement behind it:
     * a {@code rebirth} gate holds once met, while a {@code resource} gate opens when the balance
     * reaches the value and closes again when the player spends it.
     *
     * <p>Only the requirement types that read their progress out of player state answer against a
     * player context. A type that does not makes {@link RequirementService} throw, and a mis-typed
     * branch gate should cost that one branch rather than the whole menu, so the miss is caught,
     * logged, and the branch is locked.
     */
    public boolean isBranchAvailable(SimulatorPlayer simulatorPlayer,
                                      QuestBranchDefinition branchDefinition) {
        if (branchDefinition.getRequirements().isEmpty()) {
            return true;
        }

        try {
            return requirementService.areRequirementsCompleted(branchDefinition,
                    new PlayerRequirementContext(simulatorPlayer));
        } catch (IllegalStateException exception) {
            log.warn("Could not resolve the requirements of a quest branch, locking it instead. branchId={}, branchDisplayName={}, reason={}",
                    branchDefinition.getId(), branchDefinition.getDisplayName(),
                    exception.getMessage(), exception);
            return false;
        }
    }

    /**
     * Whether every parent of the quest is finished. An unfinished or absent parent blocks, so a
     * parent id that names nothing can never make a quest look available.
     */
    private boolean areParentsCompleted(SimulatorPlayer simulatorPlayer, QuestDefinition questDefinition) {
        PlayerQuestStore store = simulatorPlayer.getQuestStore();
        for (String parentId : questDefinition.getParents()) {
            QuestData parent = parentId == null ? null : store.getQuest(parentId).orElse(null);
            if (parent == null || !isCompleted(simulatorPlayer, parent)) {
                return false;
            }
        }
        return true;
    }

    private ClaimResult reject(SimulatorPlayer simulatorPlayer,
                               String branchId,
                               String questId,
                               ClaimResult result) {
        log.warn("Refused to give a quest. result={}, playerId={}, branchId={}, questId={}",
                result, simulatorPlayer.getId(), branchId, questId);
        return result;
    }

    public Optional<QuestDefinition> getQuestDefinition(String questId) {
        return Optional.ofNullable(questConfig.get().getQuestDefinition(questId));
    }

    public QuestDefinition requireQuestDefinition(String questId) {
        return getQuestDefinition(questId)
                .orElseThrow(() -> new IllegalStateException("No quest found for: %s".formatted(questId)));
    }

    public Optional<QuestBranchDefinition> getQuestBranchDefinition(String branchId) {
        return questConfig.get().getBranches().stream()
                .filter(branch -> branch.getId().equals(branchId))
                .findFirst();
    }

    public QuestBranchDefinition requireQuestBranchDefinition(String branchId) {
        return getQuestBranchDefinition(branchId)
                .orElseThrow(() -> new IllegalStateException("No quest branch found for: %s".formatted(branchId)));
    }

    public List<QuestBranchDefinition> getQuestBranches() {
        return questConfig.get().getBranches();
    }

    public QuestMenuSettings getMenuSettings() {
        return questConfig.get().getMenuSettings();
    }

    /**
     * Re-attaches the config half of every held quest, so a stored quest reflects the current
     * config rather than the copy that was current when it was accepted.
     *
     * <p>Run at load rather than at accept time: a config reload can change a quest's requirements
     * after a player accepted it, and the stored {@link QuestData} holds its own copy of them.
     */
    public void normalizeQuests(SimulatorPlayer simulatorPlayer) {
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        for (QuestData questData : questStore.getQuests().values()) {
            String questId = questData.getId();
            getQuestDefinition(questId).ifPresentOrElse(
                    questDefinition -> applyDefinition(questData, questDefinition),
                    () -> log.warn("Could not find the definition of a held quest, skipping it. playerId={}, questId={}",
                            simulatorPlayer.getId(), questId)
            );
        }
    }

    /**
     * Copies the config-owned half of a quest onto its held record.
     *
     * <p>Shared by {@link #claim} and {@link #normalizeQuests} so the two cannot drift: a quest
     * taken now and a quest loaded from storage have to end up in the same shape.
     *
     * <p>Duplicate requirement ids collapse rather than throwing. {@code Collectors#toMap} without a
     * merge function raises on a duplicate key, and a config that names one requirement id twice
     * should cost the player one requirement, not the whole quest.
     */
    private static void applyDefinition(QuestData questData, QuestDefinition questDefinition) {
        questData.setRequirements(questDefinition.getRequirements().stream()
                .collect(Collectors.toMap(Requirement::getId, Function.identity(), (first, _) -> first)));
        questData.setRewards(questDefinition.getRewards());
    }
}
```

- [ ] **Step 6: Delegate the branch gate from `QuestMenu`**

In `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java`:

Replace the whole private `isBranchAvailable(PlayerRequirementContext, QuestBranchDefinition)` method with nothing, and change the call site in `open`:

```java
        var context = new PlayerRequirementContext(simulatorPlayer);
```
becomes
```java
```
(delete the line — the context was only ever built for the gate), and

```java
                    isBranchAvailable(context, branchDefinition)
```
becomes
```java
                    questService.isBranchAvailable(simulatorPlayer, branchDefinition)
```

Delete the now-unused `import dev.matswuuu.simulator.requirement.PlayerRequirementContext;`.

Also delete the private `isBranchAvailable` method and its javadoc in full.

- [ ] **Step 7: Fix the `SimulatorModule` construction**

In `plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java` line 660, change:

```java
        this.questService = new QuestService(requirementService, rewardService, configModule.getQuestConfig());
```
to
```java
        this.questService = new QuestService(requirementService, configModule.getQuestConfig());
```

- [ ] **Step 8: Run the test to verify it passes**

Run: `./gradlew :plugin:test --tests '*QuestServiceClaimTest*'`

Expected: PASS, 15 tests.

- [ ] **Step 9: Verify the whole repo still compiles**

Run: `./gradlew :plugin:compileJava`

Expected: BUILD SUCCESSFUL. `ClaimQuestPayloadListener` still compiles — it only calls `questMenu.open`, and its `questService` field is untouched.

Expected: BUILD SUCCESSFUL. `ClaimQuestPayloadListener` still compiles — it only calls
`questMenu.open`, and its `questService` field is untouched.

- [ ] **Step 10: Commit**

```bash
git add plugin/build.gradle.kts plugin/src/main/java/dev/matswuuu/simulator/quest/QuestService.java plugin/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java plugin/src/main/java/dev/matswuuu/simulator/SimulatorModule.java plugin/src/test/java/dev/matswuuu/simulator/quest/QuestTestFixture.java plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceClaimTest.java
git commit -m "feat(quest): give a claimed quest from one authoritative availability check"
```

---

### Task 3: The listener acts on the claim result

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/quest/listener/ClaimQuestPayloadListener.java`

**Interfaces:**
- Consumes: `QuestService#claim(SimulatorPlayer, String, String)`, `QuestService.ClaimResult`, `NotificationService.fail(SimulatorPlayer, String, Object...)` (static), `QuestMenu#open(SimulatorPlayer, String)`, `QuestClaimPayload#getBranchId()`, `QuestClaimPayload#getQuestId()`.
- Produces: nothing new. This is the wiring that makes Task 2 reachable from a client.

**No test-first step.** This task is transport wiring: the decision it reports is `QuestService.claim`'s, which Task 2 already tests exhaustively, and a `PayloadListener` needs a live `Player` to exercise. The verification here is that the plugin compiles and the existing suites stay green — claiming a red-to-green cycle that cannot exist would be theatre.

- [ ] **Step 1: Write the listener**

Replace `plugin/src/main/java/dev/matswuuu/simulator/quest/listener/ClaimQuestPayloadListener.java` in full:

```java
package dev.matswuuu.simulator.quest.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestMenu;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.quest.payload.QuestClaimPayload;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

/**
 * Answers the client's request to take a quest.
 *
 * <p>A transport adapter and nothing else: {@link QuestService#claim} decides, this reports and
 * refreshes. Nothing here throws — the channel is writable by any client, so a malformed payload
 * has to cost one request and not the listener's thread.
 */
public class ClaimQuestPayloadListener implements PayloadListener<QuestClaimPayload> {

    private final QuestService questService;
    private final QuestMenu questMenu;

    public ClaimQuestPayloadListener(QuestService questService,
                                     QuestMenu questMenu) {
        this.questService = questService;
        this.questMenu = questMenu;
    }

    @Override
    public @NotNull String getChannel() {
        return QuestClaimPayload.REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull QuestClaimPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String branchId = payload.getBranchId();
        String questId = payload.getQuestId();

        QuestService.ClaimResult result = questService.claim(simulatorPlayer, branchId, questId);
        if (result != QuestService.ClaimResult.ACCEPTED) {
            NotificationService.fail(simulatorPlayer, "§cНе удалось начать задание: %s", result);
            return;
        }

        // Re-push rather than answer with an ack, because this is the only channel that can carry
        // the refreshed `accepted` flag: there is no response payload for a claim. Re-opening the
        // same branch keeps the player where they were, so they can take the next quest in the tree
        // without navigating back to it. Task 8 is what teaches the client to read that flag.
        questMenu.open(simulatorPlayer, branchId);
    }
}
```

- [ ] **Step 2: Compile**

Run: `./gradlew :plugin:compileJava`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Run the plugin suites**

Run: `./gradlew :plugin:test`

Expected: BUILD SUCCESSFUL — Task 2's 13 claim tests plus Task 1's 4 commons tests still green. Nothing here should have changed a test.

- [ ] **Step 4: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/quest/listener/ClaimQuestPayloadListener.java
git commit -m "feat(quest): answer a claim by re-pushing the branch the player is on"
```

---

### Task 4: Progress lands under the requirement id

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListener.java` (line 35)
- Test: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListenerTest.java` (create)

**Interfaces:**
- Consumes: `QuestRequirementDelegateListener.Delegate<QuestRequirementContext>` (`getRequirements`, `addProgress`), `QuestData#addProgress(String, BigNumber)`, `QuestData#getRequirementsProgress()`, and `QuestTestFixture` from Task 2.
- Produces: nothing new. This is the fix that makes held quests actually accumulate progress; without it every requirement reads zero forever and its regression is invisible from the UI.

- [ ] **Step 1: Write the failing test**

Create `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListenerTest.java`:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.payload.QuestClaimPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestRequirementDelegateListenerTest {

    private static final String REQUIREMENT_ID = "gather-honey";
    private static final String QUEST_ID = "honey-1";

    private QuestRequirementDelegateListener delegate;
    private QuestTestFixture.TestPlayer player;
    private QuestData quest;

    @BeforeEach
    void setUp() {
        delegate = new QuestRequirementDelegateListener();
        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());
        quest = new QuestData();
        quest.setId(QUEST_ID);
        player.getQuestStore().getQuests().put(QUEST_ID, quest);
    }

    private QuestRequirementContext context() {
        return new QuestRequirementContext(player, quest);
    }

    private QuestTestFixture.TestRequirement requirement() {
        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId(REQUIREMENT_ID);
        return requirement;
    }

    /**
     * The map is keyed by requirement id, and that is the key
     * {@code QuestRequirementContext.HANDLER#getCompleted} reads. Writing the quest id instead
     * stores progress nothing can ever look up, so a held quest would sit at zero forever.
     */
    @Test
    void addProgress_storesUnderTheRequirementId() {
        delegate.addProgress(context(), requirement(), new BigNumber(3));

        assertTrue(quest.getRequirementsProgress().containsKey(REQUIREMENT_ID),
                "progress must be keyed by requirement id, found: "
                        + quest.getRequirementsProgress().keySet());
        assertEquals(3.0, quest.getRequirementsProgress().get(REQUIREMENT_ID).toDouble(), 1e-9,
                "the recorded amount must be the one that was added");
    }

    /** A quest id must not appear as a progress key, which is what the defect produced. */
    @Test
    void addProgress_neverStoresUnderTheQuestId() {
        delegate.addProgress(context(), requirement(), new BigNumber(3));

        assertTrue(quest.getRequirementsProgress().getOrDefault(QUEST_ID, BigNumber.ZERO).toDouble() == 0,
                "progress must never be keyed by quest id");
    }

    @Test
    void getRequirements_collectsTheRequirementsOfEveryHeldQuest() {
        QuestRequirementContext context = context();
        quest.setRequirements(java.util.Collections.singletonMap(REQUIREMENT_ID, requirement()));

        assertEquals(1, delegate.getRequirements(context).size(),
                "a held quest's requirements must be offered to the requirement service");
    }
}
```

Remove the unused `QuestClaimPayload` import before running.

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :plugin:test --tests '*QuestRequirementDelegateListenerTest*'`

Expected: FAIL — `addProgress_storesUnderTheRequirementId` finds only `honey-1` as a key, because the listener writes the quest id.

- [ ] **Step 3: Fix the key**

In `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListener.java`, replace `addProgress`:

```java
    /**
     * Records progress against the quest the context is for.
     *
     * <p>The key is the requirement id, not the quest id: {@code QuestData#requirementsProgress} is
     * read back by {@code QuestRequirementContext.HANDLER#getCompleted} under
     * {@code requirement.getId()}, so a quest id would park progress nothing can ever look up.
     * {@code GuideRequirementDelegateListener} writes the requirement id for the same reason.
     */
    @Override
    public void addProgress(QuestRequirementContext context,
                            Requirement requirement,
                            BigNumber count) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        QuestData quest = context.getQuest();
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        questStore.getQuest(quest.getId())
                .ifPresent(questData -> questData.addProgress(requirement.getId(), count));
    }
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :plugin:test --tests '*QuestRequirementDelegateListenerTest*'`

Expected: PASS, 3 tests.

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListener.java plugin/src/test/java/dev/matswuuu/simulator/quest/QuestRequirementDelegateListenerTest.java
git commit -m "fix(quest): record quest progress under the requirement id"
```

---

### Task 5: The quest store survives a relog

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/quest/persistent/PlayerQuestStoreDocument.java`
- Test: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestStoreDocumentTest.java` (create)

**Interfaces:**
- Consumes: `PlayerQuestStore#getQuests()`, `QuestDocument.from(QuestData)`, `QuestDocument.to(QuestDocument)` — both already implemented.
- Produces: working `PlayerQuestStoreDocument.from(PlayerQuestStore)` and `PlayerQuestStoreDocument.to(PlayerQuestStoreDocument)`. `SimulatorPlayerDocument` already calls both, so nothing else needs wiring.

- [ ] **Step 1: Write the failing test**

Create `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestStoreDocumentTest.java`:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.persistent.PlayerQuestStoreDocument;
import dev.matswuuu.simulator.quest.persistent.QuestDocument;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestStoreDocumentTest {

    private static QuestData quest(String id, double progress) {
        QuestData quest = new QuestData();
        quest.setId(id);
        Map<String, BigNumber> requirementsProgress = new HashMap<>();
        requirementsProgress.put("gather-honey", new BigNumber(progress));
        quest.setRequirementsProgress(requirementsProgress);
        return quest;
    }

    @Test
    void roundTrip_preservesEveryHeldQuestAndItsProgress() {
        PlayerQuestStore store = new PlayerQuestStore();
        store.getQuests().put("honey-1", quest("honey-1", 3));
        store.getQuests().put("bees-1", quest("bees-1", 7));

        PlayerQuestStore restored = PlayerQuestStoreDocument.to(PlayerQuestStoreDocument.from(store));

        assertEquals(2, restored.getQuests().size(), "every held quest must survive the round trip");
        assertEquals(3.0, restored.getQuest("honey-1").orElseThrow()
                        .getRequirementsProgress().get("gather-honey").toDouble(), 1e-9,
                "recorded progress must survive the round trip");
        assertEquals(7.0, restored.getQuest("bees-1").orElseThrow()
                        .getRequirementsProgress().get("gather-honey").toDouble(), 1e-9,
                "a second quest's progress must survive independently");
    }

    @Test
    void from_emptyStore_writesAnEmptySetRatherThanNull() {
        PlayerQuestStoreDocument document = PlayerQuestStoreDocument.from(new PlayerQuestStore());

        assertNotNull(document.getQuests(), "an empty store must still write a set");
        assertTrue(document.getQuests().isEmpty(), "an empty store must write no quests");
    }

    /**
     * A document written before this field existed carries no {@code quests} key. Gson leaves the
     * field at its initialiser, but a hand-built or legacy document can carry an explicit null, and
     * a returning player must load as an empty store rather than be kicked.
     */
    @Test
    void to_nullQuestsSet_loadsAsAnEmptyStore() {
        PlayerQuestStoreDocument document = new PlayerQuestStoreDocument();
        document.setQuests(null);

        PlayerQuestStore store = PlayerQuestStoreDocument.to(document);

        assertNotNull(store.getQuests(), "a document without quests must still yield a store");
        assertTrue(store.getQuests().isEmpty(), "a document without quests must load as no quests");
    }

    @Test
    void questDocument_carriesOnlyTheIdAndProgress() {
        QuestDocument document = QuestDocument.from(quest("honey-1", 3));

        assertEquals("honey-1", document.getId(), "the quest id must be persisted");
        assertEquals(1, document.getRequirementsProgress().size(),
                "progress must be persisted");
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :plugin:test --tests '*QuestStoreDocumentTest*'`

Expected: FAIL — `roundTrip_preservesEveryHeldQuestAndItsProgress` finds an empty store, because `PlayerQuestStoreDocument.from` writes nothing.

- [ ] **Step 3: Implement `from` and `to`**

Replace `plugin/src/main/java/dev/matswuuu/simulator/quest/persistent/PlayerQuestStoreDocument.java` in full:

```java
package dev.matswuuu.simulator.quest.persistent;

import dev.matswuuu.simulator.quest.PlayerQuestStore;
import dev.matswuuu.simulator.quest.QuestData;
import lombok.Data;

import java.util.LinkedHashSet;
import java.util.Set;

@Data
public class PlayerQuestStoreDocument {

    private Set<QuestDocument> quests = new LinkedHashSet<>();

    /**
     * Only the id and the recorded progress are written. Requirements and rewards are config, and
     * {@code QuestService#normalizeQuests} re-attaches them from the current config on load — so
     * persisting them would only let a stale copy survive a config change.
     */
    public static PlayerQuestStoreDocument from(PlayerQuestStore store) {
        PlayerQuestStoreDocument document = new PlayerQuestStoreDocument();
        Set<QuestDocument> quests = new LinkedHashSet<>();
        for (QuestData questData : store.getQuests().values()) {
            quests.add(QuestDocument.from(questData));
        }
        document.setQuests(quests);
        return document;
    }

    public static PlayerQuestStore to(PlayerQuestStoreDocument document) {
        PlayerQuestStore store = new PlayerQuestStore();
        // A document written before quests were persisted carries no set at all. That has to read
        // as "held nothing" rather than throw, or a returning player cannot load.
        if (document.getQuests() == null) {
            return store;
        }
        for (QuestDocument questDocument : document.getQuests()) {
            store.getQuests().put(questDocument.getId(), QuestDocument.to(questDocument));
        }
        return store;
    }
}
```

A `LinkedHashSet` rather than a `HashSet` for the persisted set: it keeps the write order stable, which keeps the stored document byte-stable across saves of an unchanged store.

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :plugin:test --tests '*QuestStoreDocumentTest*'`

Expected: PASS, 4 tests.

- [ ] **Step 5: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/quest/persistent/PlayerQuestStoreDocument.java plugin/src/test/java/dev/matswuuu/simulator/quest/QuestStoreDocumentTest.java
git commit -m "feat(quest): persist the quests a player holds"
```

---

### Task 6: Held quests are re-read from config on load

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/player/SimulatorPlayerInitializer.java` (field, constructor, `initializeData`)
- Test: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceNormalizeTest.java` (create)

**Interfaces:**
- Consumes: `QuestService#normalizeQuests(SimulatorPlayer)` from Task 2, `QuestTestFixture` from Task 2.
- Produces: a `QuestService` parameter on the `SimulatorPlayerInitializer` constructor. **This is a source-breaking change for every downstream subclass** — the game module's `getPlayerInitializer()` implementation must pass it to `super(...)`. `SimulatorModule` needs no edit: it already holds a `protected QuestService questService` that the subclass reads.

- [ ] **Step 1: Write the failing test**

Create `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceNormalizeTest.java`:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.requirement.RequirementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestServiceNormalizeTest {

    private RequirementService requirementService;
    private QuestTestFixture.TestPlayer player;
    private QuestDefinition definition;
    private StatReward reward;
    private QuestService questService;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());

        QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
        requirement.setId("gather-honey");
        // Reward is abstract; StatReward is concrete and nothing under test calls isAncestorTo,
        // which is the only member that would touch its null Stat.
        reward = new StatReward();

        definition = new QuestDefinition();
        definition.setId("honey-1");
        definition.setDisplayName("Honey");
        definition.setRequirements(Set.of(requirement));
        definition.setRewards(List.of(reward));
        definition.setParents(Collections.emptyList());

        QuestBranchDefinition branch = new QuestBranchDefinition();
        branch.setId("main");
        branch.setDisplayName("Main");
        branch.setQuests(List.of(definition));

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch));

        questService = new QuestService(requirementService, QuestTestFixture.config(config));
    }

    /**
     * The stored shape is what comes back from the database, and it carries only the id and the
     * recorded progress — requirements and rewards are config and have to be re-attached, or the
     * quest reads as having no requirements at all.
     */
    @Test
    void normalizeQuests_reattachesRequirementsAndRewards() {
        QuestData stored = new QuestData();
        stored.setId("honey-1");
        stored.getRequirementsProgress().put("gather-honey", new BigNumber(2));
        player.getQuestStore().getQuests().put("honey-1", stored);

        questService.normalizeQuests(player);

        QuestData normalized = player.getQuestStore().getQuest("honey-1").orElseThrow();
        assertTrue(normalized.getRequirements().containsKey("gather-honey"),
                "requirements must be re-attached from config");
        assertEquals(List.of(reward), normalized.getRewards(),
                "rewards must be re-attached from config, not left null by a self-assignment");
        assertEquals(2.0, normalized.getRequirementsProgress().get("gather-honey").toDouble(), 1e-9,
                "normalizing must not disturb recorded progress");
    }

    @Test
    void normalizeQuests_picksUpARequirementsChangeFromConfig() {
        QuestData stored = new QuestData();
        stored.setId("honey-1");
        player.getQuestStore().getQuests().put("honey-1", stored);

        QuestTestFixture.TestRequirement added = new QuestTestFixture.TestRequirement();
        added.setId("gather-bees");
        definition.setRequirements(Set.of(added));

        questService.normalizeQuests(player);

        assertTrue(player.getQuestStore().getQuest("honey-1").orElseThrow()
                        .getRequirements().containsKey("gather-bees"),
                "a requirement added to config after the quest was taken must appear on the next load");
    }

    /** A quest whose definition has been deleted from config is warned about, not fatal. */
    @Test
    void normalizeQuests_leavesAnUnknownQuestAlone() {
        QuestData orphan = new QuestData();
        orphan.setId("removed-from-config");
        player.getQuestStore().getQuests().put("removed-from-config", orphan);

        questService.normalizeQuests(player);

        assertTrue(player.getQuestStore().getQuest("removed-from-config").isPresent(),
                "an unrecognised held quest must be left in place rather than dropped");
    }
}
```

- [ ] **Step 2: Run the test to verify it passes**

Run: `./gradlew :plugin:test --tests '*QuestServiceNormalizeTest*'`

Expected: PASS, 3 tests — `applyDefinition` was already fixed in Task 2, so this task's test pins behaviour that now exists. If it fails, Task 2's `applyDefinition` regressed.

- [ ] **Step 3: Add the dependency to `SimulatorPlayerInitializer`**

In `plugin/src/main/java/dev/matswuuu/simulator/player/SimulatorPlayerInitializer.java`:

Add the import:
```java
import dev.matswuuu.simulator.quest.QuestService;
```

Add the field next to `battlePassService`:
```java
    protected final BattlePassService battlePassService;
    protected final QuestService questService;
```

Add the constructor parameter after `battlePassService`:
```java
                                         BattlePassService battlePassService,
                                         QuestService questService,
```
and the assignment in the constructor body:
```java
        this.battlePassService = battlePassService;
        this.questService = questService;
```

- [ ] **Step 4: Call `normalizeQuests` at load**

In the same file, inside `initializeData`, immediately after the existing battle-pass line:

```java
        battlePassService.resetPlayerQuests(simulatorPlayer);
        // Held quests carry their own copy of the config half, so it is re-read here rather than
        // at accept time: a config reload can change a quest's requirements or rewards after the
        // player took it, and nothing else would refresh that copy before it is read.
        questService.normalizeQuests(simulatorPlayer);
        registerBoosterProviders(simulatorPlayer);
```

- [ ] **Step 5: Compile**

Run: `./gradlew :plugin:compileJava`

Expected: BUILD SUCCESSFUL. No subclass of `SimulatorPlayerInitializer` exists in this repository, so nothing else here needs updating.

- [ ] **Step 6: Run the plugin suites**

Run: `./gradlew :plugin:test`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Report the downstream break**

Note for the final report, not a code change: any module outside this repository that subclasses `SimulatorPlayerInitializer` must add `questService` to its `super(...)` call. `SimulatorModule` already exposes a `protected QuestService questService` for it to pass.

- [ ] **Step 8: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/player/SimulatorPlayerInitializer.java plugin/src/test/java/dev/matswuuu/simulator/quest/QuestServiceNormalizeTest.java
git commit -m "feat(quest): re-read held quests from config when a player loads"
```

---

### Task 7: The HUD becomes a view of the store

**Files:**
- Modify: `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java`
- Test: `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java` (create)

**Interfaces:**
- Consumes: `QuestService#getQuestBranches()`, `QuestService#getQuestDefinition(String)`, `PlayerQuestStore#getQuests()`, `QuestHudPayload`, and `QuestTestFixture` from Task 2.
- Produces: `QuestHudProvider(QuestService, RequirementService)` — **unchanged signature**, so `SimulatorModule` needs no edit. `snapshot` keeps returning `QuestHudPayload`; `select` is deleted.

- [ ] **Step 1: Write the failing test**

Create `plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java`:

```java
package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestConfig;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import dev.matswuuu.simulator.requirement.RequirementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestHudProviderTest {

    private RequirementService requirementService;
    private QuestTestFixture.TestPlayer player;
    private QuestHudProvider provider;

    @BeforeEach
    void setUp() {
        requirementService = new RequirementService();
        player = new QuestTestFixture.TestPlayer(UUID.randomUUID());
        provider = new QuestHudProvider(questService(), requirementService);
    }

    private QuestService questService() {
        List<QuestDefinition> definitions = new ArrayList<>();
        for (String id : new String[]{"first", "second", "third"}) {
            QuestTestFixture.TestRequirement requirement = new QuestTestFixture.TestRequirement();
            requirement.setId("req-" + id);
            QuestDefinition definition = new QuestDefinition();
            definition.setId(id);
            definition.setDisplayName(id);
            definition.setRequirements(Set.of(requirement));
            definition.setRewards(Collections.emptyList());
            definition.setParents(Collections.emptyList());
            definitions.add(definition);
        }

        QuestBranchDefinition branch = new QuestBranchDefinition();
        branch.setId("main");
        branch.setDisplayName("Main");
        branch.setQuests(definitions);

        QuestConfig config = new QuestConfig();
        config.setBranches(List.of(branch));

        return new QuestService(requirementService, QuestTestFixture.config(config));
    }

    /** BigNumber publishes only ZERO, so the full target is written out. */
    private void progress(double fraction) {
        requirementService.registerHandler(
                QuestTestFixture.handler(new BigNumber(1), new BigNumber(fraction)));
    }

    private void hold(String questId) {
        QuestData quest = new QuestData();
        quest.setId(questId);
        player.getQuestStore().getQuests().put(questId, quest);
    }

    @Test
    void snapshot_emptyStore_hasNoQuests() {
        assertEquals(0, provider.snapshot(player).getQuests().size(),
                "a player holding nothing has no HUD quests");
    }

    @Test
    void snapshot_listsExactlyTheHeldQuests() {
        hold("first");
        hold("third");

        List<String> ids = provider.snapshot(player).getQuests().stream()
                .map(QuestHudPayload.Quest::getId)
                .toList();

        assertEquals(List.of("first", "third"), ids, "only held quests may appear");
    }

    /**
     * The store is a HashMap, and the payload is compared by value to decide whether to ship, so a
     * map-order snapshot would compare unequal to an identical previous one and re-send on every
     * 20-tick poll for every online player. Two snapshots of one store must be equal.
     */
    @Test
    void snapshot_isStableAcrossCalls() {
        hold("first");
        hold("second");
        hold("third");
        progress(0.5);

        assertEquals(provider.snapshot(player), provider.snapshot(player),
                "an unchanged store must produce an equal payload so the poll stops re-sending");
    }

    @Test
    void snapshot_ordersByConfigAppearanceNotByStoreOrder() {
        Map<String, QuestData> quests = new HashMap<>();
        for (String id : new String[]{"first", "second", "third"}) {
            QuestData quest = new QuestData();
            quest.setId(id);
            quests.put(id, quest);
        }
        player.getQuestStore().setQuests(quests);
        progress(0.5);

        List<String> ids = provider.snapshot(player).getQuests().stream()
                .map(QuestHudPayload.Quest::getId)
                .toList();

        assertEquals(List.of("first", "second", "third"), ids,
                "quest order must come from the config, not from the store's iteration order");
    }

    @Test
    void snapshot_dropsAQuestThePlayerHasFinished() {
        hold("first");
        hold("second");
        progress(1.0);

        assertEquals(List.of(), provider.snapshot(player).getQuests().stream()
                        .map(QuestHudPayload.Quest::getId).toList(),
                "a quest with every requirement met is no longer something to work on");
    }

    @Test
    void snapshot_changesWhenProgressChanges() {
        hold("first");
        progress(0.25);
        QuestHudPayload before = provider.snapshot(player);

        progress(0.75);
        QuestHudPayload after = provider.snapshot(player);

        assertNotEquals(before, after, "a progress change must produce a different payload");
    }

    @Test
    void snapshot_carriesTheRequirementRows() {
        hold("first");
        progress(0.5);

        QuestHudPayload.Quest quest = provider.snapshot(player).getQuests().get(0);

        assertEquals("first", quest.getId(), "the held quest must be the one reported");
        assertEquals(1, quest.getRequirements().size(), "one requirement must produce one row");
        assertEquals(0.5, quest.getRequirements().get(0).getProgress(), 1e-9,
                "the row must carry the resolved progress");
    }

    /** A quest deleted from config must not break the poll or appear. */
    @Test
    void snapshot_skipsAHeldQuestWhoseDefinitionIsGone() {
        hold("first");
        hold("deleted-from-config");
        progress(0.5);

        List<String> ids = provider.snapshot(player).getQuests().stream()
                .map(QuestHudPayload.Quest::getId)
                .toList();

        assertTrue(ids.contains("first"), "the resolvable quest must still appear");
        assertTrue(!ids.contains("deleted-from-config"),
                "a held quest with no definition must be skipped, not rendered");
    }
}
```

Note: `snapshot_ordersByConfigAppearanceNotByStoreOrder` calls `setQuests` with a `HashMap` whose iteration order differs from config order. That is the point — it is the only way to make the ordering guarantee observable rather than assumed. `PlayerQuestStore` is `@Data`, so the setter exists.

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :plugin:test --tests '*QuestHudProviderTest*'`

Expected: FAIL — `snapshot_emptyStore_hasNoQuests` reports three quests, because the current provider lists every config quest whose parents are satisfied, and these three have no parents.

- [ ] **Step 3: Rewrite `QuestHudProvider`**

Replace `plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java` in full:

```java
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
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the quest HUD snapshot for a player: the quests they hold and have not finished.
 *
 * <p>A view of {@link PlayerQuestStore}, not a recomputation of which quests look available. A quest
 * reaches the HUD by being taken in the menu and leaves it by being finished, and nothing here
 * decides either — {@link QuestService#claim} does.
 *
 * <p>Completion is computed exactly as
 * {@link dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData#isCompleted()} computes it,
 * so the HUD and the quest menu can never disagree about whether a quest is done.
 */
@Slf4j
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
     * <p>The row carries no {@code BigNumber}: {@code BigNumber} has identity equality (its
     * {@code equals} methods are overloads, with no {@code equals(Object)}), so a payload containing
     * one would never compare equal to the previous snapshot and the server would re-send it on every
     * poll. It carries the preformatted {@code progressText} instead, so the colourised string is
     * produced once here rather than per client render.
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
     * <p>{@code BigNumberRequirement#value} carries {@code @NotNull} but no {@code @Positive}, so the
     * config loader rejects an absent target and accepts a zero one. Both reach this method through
     * {@link #snapshot}: {@code RequirementHandler#getProgress} is
     * {@code completed.copy().divide(required).toDouble()}, and {@code BigNumber#divide} throws
     * {@code ArithmeticException} on a zero divisor while a null target is dereferenced outright. A
     * handler that overrides {@code getProgress} can also arrive here with a null or zero
     * {@code required} and a progress of its own.
     *
     * <p>Reporting no progress keeps the row on the HUD as work the player can still make, which is the
     * choice this class already makes for a requirement with no id.
     */
    private static boolean hasTarget(RequirementData data) {
        BigNumber required = data.getRequired();
        return required != null && required.toDouble() != 0;
    }

    private static boolean isCompleted(List<QuestHudPayload.Requirement> requirements) {
        // Vacuously true for an empty list, matching QuestMenuPayload.QuestData#isCompleted().
        // QuestDefinition#getRequirements is @NotEmpty so this cannot arise from config, but the
        // two views must agree by construction.
        return requirements.stream().allMatch(requirement -> requirement.getProgress() >= 1);
    }
}
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :plugin:test --tests '*QuestHudProviderTest*'`

Expected: PASS, 8 tests.

- [ ] **Step 5: Run the whole plugin suite**

Run: `./gradlew :plugin:test`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java plugin/src/test/java/dev/matswuuu/simulator/quest/QuestHudProviderTest.java
git commit -m "refactor(quest): drive the quest HUD from the quests a player holds"
```

---

### Task 8: The click, the branch id, and `PARTIAL`

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java`
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/QuestListElement.java`
- Modify: `mod/src/test/java/dev/matswuuu/simulator/quest/QuestListElementTest.java`

**Interfaces:**
- Consumes: `QuestClaimPayload.REQUEST`, `QuestClaimPayload(String branchId, String questId)` from `commons`; `QuestMenuPayload.QuestData#isAccepted()` from Task 1; `GraphNodeState`, `GraphNodeElement#getState()`, `AbstractV3#distance(AbstractV3)`, `GLUtils.getMousePos()`, `MessageService.get().sendJson(String, Object)`.
- Produces: nothing consumed elsewhere. This is the client half of the feature.

**This module is Java 8.** No `var`, no records, no `List.of`.

- [ ] **Step 1: Write the failing test**

Append to `mod/src/test/java/dev/matswuuu/simulator/quest/QuestListElementTest.java`. Add these imports:

```java
import dev.matswuuu.simulator.element.graph.GraphNodeState;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.requirement.RequirementData;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
```

and add `import static org.junit.jupiter.api.Assertions.assertTrue;` alongside the existing `assertEquals`.

Then add these tests:

```java
    /**
     * A quest as the payload carries it. Completion is not a field: it is derived from the
     * requirement rows, so a "completed" quest here is one carrying a row that is already full.
     */
    private static QuestData quest(String id, boolean accepted, boolean completed, String... parents) {
        RequirementData requirement = new RequirementData();
        requirement.setProgress(completed ? 1.0 : 0.0);
        QuestData quest = new QuestData();
        quest.setId(id);
        quest.setDisplayName(id);
        quest.setAccepted(accepted);
        quest.setRequirements(completed
                ? Collections.singletonList(requirement)
                : Collections.<RequirementData>emptyList());
        quest.setParents(Arrays.asList(parents));
        return quest;
    }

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

    /** Completion has to beat acceptance, or a finished quest would render as in progress. */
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
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :mod:test --tests '*QuestListElementTest*'`

Expected: compilation failure — `QuestData` has no `setAccepted`.

- [ ] **Step 3: Update `stateOf` in the mod `QuestMenu`**

In `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java`, replace `stateOf`:

```java
    /**
     * The node state the server's payload describes.
     *
     * <p>Completion first: an accepted quest that is also finished is finished, and checking
     * acceptance first would render it as still in progress. Acceptance next, because a quest the
     * player already holds must not read as available — the server would refuse a second claim, and a
     * node that offers a click it will refuse is a node that lies.
     *
     * <p>A parent id that resolves to nothing counts as unfinished, so a dangling id can never make a
     * quest look available.
     */
    private static GraphNodeState stateOf(QuestData quest,
                                          Map<String, QuestData> quests) {
        if (quest.isCompleted()) {
            return GraphNodeState.MAXED;
        }
        if (quest.isAccepted()) {
            return GraphNodeState.PARTIAL;
        }
        List<String> parents = quest.getParents();
        boolean parentsDone = parents.stream()
                .map(quests::get)
                .allMatch(parent -> parent != null && parent.isCompleted());
        return parentsDone ? GraphNodeState.AVAILABLE : GraphNodeState.LOCKED;
    }
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew :mod:test --tests '*QuestListElementTest*'`

Expected: PASS, 15 tests (8 existing + 7 new).

- [ ] **Step 5: Record the branch id and send the claim on a click**

In the same file, add a field near the other state fields:

```java
    /** The branch currently on screen, so a node click can name it. Set in {@link #openBranch}. */
    private String branchId;
```

In `openBranch(QuestBranch branch)`, add the assignment as the first statement:

```java
    private void openBranch(QuestBranch branch) {
        this.branchId = branch.getId();
        nodeStates = resolveStates(branch.getQuests());
```

Add the release handler next to the existing press handler in `createQuestElement`:

```java
        element.registerEvent(MouseLeftReleaseEvent.class, event -> onNodeRelease(element, quest));
```

And add the method:

```java
    /**
     * Asks the server for the quest when the gesture was a click on an available node.
     *
     * <p>The press recorded where the cursor went down. If it has travelled further than
     * {@link #NODE_CLICK_TOLERANCE} since, the player dragged the graph and merely happened to let
     * go over a node, so the release is not a click on it.
     *
     * <p>Only an {@code AVAILABLE} node is claimable. The server re-checks all of this — a client can
     * write to the channel — but a node that offers a click the server will refuse is a node that
     * lies, and {@link QuestHelpElement} only advertises the action on an available node.
     */
    private void onNodeRelease(GraphNodeElement element, QuestData quest) {
        V3 press = nodePressPos;
        nodePressPos = null;
        if (press == null || element.getState() != GraphNodeState.AVAILABLE) {
            return;
        }
        if (press.distance(GLUtils.getMousePos()) > NODE_CLICK_TOLERANCE) {
            return;
        }
        MessageService.get().sendJson(QuestClaimPayload.REQUEST,
                new QuestClaimPayload(branchId, quest.getId()));
    }
```

Add the imports:
```java
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.quest.payload.QuestClaimPayload;
```

- [ ] **Step 6: Add the accepted glyph to the quest list**

In `mod/src/main/java/dev/matswuuu/simulator/quest/QuestListElement.java`, replace the label construction in `questRow`:

```java
    /**
     * The mark in front of a quest's name: a tick once it is finished, a dot once the player is
     * working on it, an empty circle while it is still to be taken. Without the middle case an
     * accepted quest is indistinguishable from an available one, and the list would offer a claim the
     * server refuses.
     */
    private static String marker(QuestData quest) {
        if (quest.isCompleted()) {
            return "§a\uE3F2§r";
        }
        return quest.isAccepted() ? "§e\uE3F2§r" : "§c\uE3FB§r";
    }
```

and change the label line to:

```java
        Text label = new Text(marker(quest) + " " + quest.getDisplayName())
                .setClientAutoSkip(rowWidth(details) / 2);
```

- [ ] **Step 7: Build both modules**

Run: `./gradlew :mod:build :plugin:build :commons:build`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Run every suite in the repo**

Run: `./gradlew test`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 9: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java mod/src/main/java/dev/matswuuu/simulator/quest/QuestListElement.java mod/src/test/java/dev/matswuuu/simulator/quest/QuestListElementTest.java
git commit -m "feat(quest): take a quest by clicking its node in the menu"
```

---

## Self-Review

**Spec coverage.** Every section of the spec maps to a task: §1 `claim`/`ClaimResult`/branch gate → Task 2; §2 `isCompleted` and the three defects → Tasks 2, 4, 6; §3 the click seam, the `accepted` flag, `PARTIAL`, the list glyph → Tasks 1, 8; §4 the re-push → Task 3; §5 the store-driven HUD → Task 7; §6 persistence and load-time normalize → Tasks 5, 6; the Testing section's suites → Tasks 1, 2, 4, 5, 6, 7, 8. Out-of-scope items from the spec (reward claiming, animation suppression, configurable HUD settings, `EXCLUDED`/`AFFORDABLE`) are implemented nowhere, as intended.

**Placeholder scan.** The plan contains no scaffolding to delete and nothing left to fill in. Three defects were found and fixed during self-review rather than shipped as instructions to the implementer: two empty stub methods in the Task 2 suite, a superseded duplicate helper in the Task 8 suite, and a self-assigning `questService` field in the Task 7 suite. No "TBD", no "add appropriate error handling", no "similar to Task N".

**Type consistency.** `QuestService(RequirementService, ConfigSupplier<QuestConfig>)` is introduced in Task 2 and used unchanged in Tasks 2, 6, 7. `ClaimResult` is introduced in Task 2 and referenced in Task 3 with the same six constants. `QuestTestFixture.config/handler/throwingHandler/TestPlayer` are introduced in Task 2 and consumed by Tasks 4, 6, 7 without redefinition. `isCompleted(SimulatorPlayer, QuestData)` is introduced in Task 2 and called from `areParentsCompleted` in the same file. `QuestData#isAccepted`/`setAccepted` are introduced in Task 1 and read in Task 8. `applyDefinition` is introduced in Task 2 and shared by `claim` and `normalizeQuests`. `QuestHudProvider(QuestService, RequirementService)` is unchanged from today's signature, so `SimulatorModule` needs no edit in Task 7.

**Facts checked against the code rather than assumed.** Five claims in an earlier draft of this plan were wrong and are corrected above: `BigNumber` publishes only `ZERO`, so the HUD suite writes `new BigNumber(1)` for a full target; `Reward` is abstract, so both plugin suites construct a bare `StatReward`; `SimulatorPlayerSettings` lives in `dev.matswuuu.simulator.player` in `commons`, not in a `player.settings` package; `ConfigSupplier` declares two abstract methods and so cannot be a lambda; and the mod suite ends at 15 tests, not 14.