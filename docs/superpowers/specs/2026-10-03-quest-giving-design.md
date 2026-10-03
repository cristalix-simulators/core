# Quest Giving — Design

Date: 2026-10-03
Status: approved, awaiting implementation plan
Modules touched: `commons`, `plugin`, `mod`

## Goal

A player opens the quest menu, left-clicks a quest node that is available, and the server
gives them that quest. The quest then exists as a `QuestData` in their `PlayerQuestStore`,
progress accumulates against it, it survives a relog, and the quest HUD becomes a view of
exactly those quests instead of a recomputation of which quests look available.

## Supersedes part of `2026-10-02-quest-hud-port-design.md`

That spec is landed and stays as the record of the HUD port. Two of its statements are
overturned here, and one of them is the point of this change:

- **"Only quests that are *available* appear"** (`QuestHudProvider`, that spec's Availability
  section). Replaced. The HUD now lists the quests in `PlayerQuestStore`.
- **Its "Known limitation: per-quest progress is never stored" section.** All three defects it
  lists are fixed here, so the section is obsolete. It also listed reward claiming and the
  progress pipeline as explicitly out of scope for the HUD port; both are in scope now.

Nothing else in that spec changes. The `QuestHudPayload` wire shape, the `KEY` constant, the
`HudService.registerDataProvider` / `registerHudUpdater` pairing, and the three HUD element
classes all stay as they are.

## Decisions

These were settled with the requester before this document was written.

| Question | Decision |
|---|---|
| What does the HUD show? | Only accepted quests, completed ones dropped. Nothing shows until the player accepts something. |
| What unlocks a quest for accepting? | All parents **completed**. The existing rule is unchanged. |
| How does the client learn the accept succeeded? | The server re-pushes `QuestMenuPayload` for the same branch. No ack payload, no client-side state cache. |
| How does an accepted-but-unfinished quest look? | `GraphNodeState.PARTIAL` — its own node frame, anchors the path chain, third glyph in the list. |
| Is persistence in scope? | Yes. Without it the quest is lost on relog. |
| Where does `QuestService` reach the player initializer? | A new `SimulatorPlayerInitializer` constructor parameter. Confirmed by the requester. |
| Are plugin unit tests in scope? | Yes — `plugin`'s suites come back. See §Testing. |

## Architecture

The server owns every decision. The client renders what it is told and sends intent.

```
[mod]  QuestMenu node, state == AVAILABLE
         |  left click (press + release within tolerance, so a pan is not a click)
         v
       MessageService.send(QuestClaimPayload{branchId, questId})      sim:quest-claim
         |
         v
[plugin] ClaimQuestPayloadListener
         |
         v
       QuestService.claim(player, branchId, questId) -> ClaimResult
         |  ClaimResult != ACCEPTED -> log + message to player, no throw, no re-push
         |  ClaimResult == ACCEPTED -> PlayerQuestStore.quests.put(id, QuestData)
         v
       QuestMenu.open(player, branchId)                  re-pushes sim:quest-open
         |
         +----> mod rebuilds graph; accepted quest now renders PARTIAL

[plugin] HudService.registerDataProvider("quest-hud", ...)   polled every 20 ticks
         v
       QuestHudProvider.snapshot(player)  ->  PlayerQuestStore, in quest-config order
         |
         v
[mod]     QuestHud applies the snapshot
```

## 1. One authoritative availability check

Availability is currently computed in three shapes in three places, which is the drift the
existing comments keep apologising for (`QuestHudProvider`'s class javadoc, `select`'s dangling
parent note, `QuestMenu.feedPathFinder`). This change collapses the server side into one method.

`QuestService.claim(SimulatorPlayer player, String branchId, String questId)` — the call
`ClaimQuestPayloadListener:31` already has commented out — **returns a `ClaimResult` and does not
talk to the transport.** It performs, in order:

1. **Resolve the branch.** `getQuestBranchDefinition(branchId)` empty → `UNKNOWN_BRANCH`.
2. **Check the branch gate.** The player must have met the requirements the branch itself
   declares. This logic is lifted out of `QuestMenu.isBranchAvailable` into `QuestService`, so
   the menu and the accept path cannot diverge on branch gating. A branch with no requirements
   is open to everyone, which is what every config written before the field existed gets. A
   `RequirementService` `IllegalStateException` from a mis-typed gate locks that one branch and
   logs, matching current menu behaviour → `BRANCH_LOCKED`.
3. **Resolve the quest inside that branch.** The quest id must be declared by *this* branch's
   quest list, not merely resolvable anywhere in the config. This is what stops a payload naming
   a quest id from a branch the player cannot reach → `NOT_IN_BRANCH`.
4. **Check the player does not already have it.** `PlayerQuestStore.getQuest(questId)` present
   → `ALREADY_ACCEPTED`.
5. **Check every parent is completed.** A parent is completed when it is in the store *and*
   `isCompleted(player, parentQuestData)` — the same rule `QuestMenuPayload.QuestData#isCompleted()`
   applies, reached through §2. A null or dangling parent id is unsatisfied, so a missing parent
   can never make a quest look available. This preserves today's rule exactly; accepting is the
   only thing that is new → `PARENT_INCOMPLETE`.
6. **Give the quest.** Build a `QuestData` with the id, a copy of the definition's requirements
   and rewards, and empty progress; put it in the store → `ACCEPTED`.

### Why `claim` returns a result instead of sending the message

`SimulatorPlayer.getPlayer()` is a Bukkit `Player`. If `claim` sent the rejection message itself,
every rejection case would need a live server object, and the rejection matrix — the most
valuable thing to test here — could not be tested at all. Returning a `ClaimResult` keeps `claim`
a domain operation over config plus a store, and leaves messaging and re-pushing to the listener,
which is the transport adapter it should have been.

The enum is worth more than a `boolean`: it lets a test assert *which* rule rejected, and it lets
the listener pick a specific message instead of one generic failure.

```java
public enum ClaimResult {
    ACCEPTED, UNKNOWN_BRANCH, BRANCH_LOCKED, NOT_IN_BRANCH, ALREADY_ACCEPTED, PARENT_INCOMPLETE
}
```

`claim` logs every non-`ACCEPTED` value at `warn` with the player id, the branch id and the quest id —
it is the only thing that knows which rule fired. Turning that into a player-facing message is the
listener's, per §4. Nothing throws: this runs on a channel any client can write to, and a malformed
payload must cost one request, not the listener's thread.

### Why `QuestService` and not the listener

The listener stays a transport adapter — resolve player, call the service, re-push. The rules
live on the service so the HUD provider, the menu and the accept path are all reading one
implementation. `QuestService` already owns quest config access and `normalizeQuests`, so this
is where the knowledge belongs.

### Naming

`claim`, matching the existing `QuestClaimPayload` / `sim:quest-claim` wire contract. Renaming
the payload to `accept` would churn a channel string that is already registered and documented
for a naming preference. The javadoc states plainly that "claim" here means *take the quest*,
not *collect the reward* — reward claiming remains unimplemented and is not what this does.

## 2. Completion lives on `QuestService`, not on `QuestData`

`QuestService` gains:

```java
/** Whether every requirement of an accepted quest is met. Vacuously true with no requirements. */
public boolean isCompleted(SimulatorPlayer player, QuestData quest)
```

It builds a `QuestRequirementContext(player, quest)` and asks `RequirementService` for the
requirement rows, exactly as `QuestMenu.toQuestData` and `QuestHudProvider` already do, then
applies the same test `QuestMenuPayload.QuestData#isCompleted()` applies on the payload DTO:
every row's progress ≥ 1.

**This does not go on `QuestData`.** Resolving progress needs `RequirementService`, and
`QuestData` is a `@Data` state holder that `QuestDocument.to()` constructs by hand — giving it
a service would mean either injecting one into persisted state or a static lookup. The payload
DTO can afford a derived method because it already carries its resolved rows; `QuestData`
carries config, not resolved values.

It also cannot be a raw `BigNumber` comparison against each requirement's `required`: the
target can be null or zero (`QuestHudProvider.hasTarget` documents why), and only the handler
knows the real progress — some read global player state instead of the store.

`QuestData.getRequirements()` returns `Set.copyOf(requirements.values())`, so its iteration order
is not the config order. Anything that must be deterministic sorts by requirement id, as
`QuestHudProvider.sortedById` already does.

### Adjacent defects, fixed here

The accept path is the first code to walk these, so they get fixed rather than documented.

- **`QuestService.normalizeQuest:76`** — `questData.setRewards(questData.getRewards())` is a
  self-assignment where `questDefinition.getRewards()` was intended. A stored quest's rewards
  stay `null`, so `QuestMenu.toQuestData` would build an empty reward row for it.
- **`QuestRequirementDelegateListener.addProgress:35`** — passes `quest.getId()` into
  `QuestData.addProgress`, whose map is keyed by **requirement** id, while
  `QuestRequirementContext.HANDLER.getCompleted` reads `requirement.getId()`. No quest would
  ever record progress under a key anything reads. `GuideRequirementDelegateListener:36` does it
  correctly with `requirement.getId()`, which is the reference.

- **`QuestService`'s unused `rewardService` field.** Assigned in the constructor, never read — the
  only three references in the file are the declaration, the parameter and the assignment. `claim`
  builds a `QuestData`'s rewards straight from `QuestDefinition.getRewards()` and never needs the
  service, so the parameter is dropped. This is the only change here not strictly required by the
  feature; it is included because a dead constructor parameter on the one class this change makes
  testable would mean every test has to explain why it passes `null`.

### `normalizeQuests` on load, not at accept

Normalizing at load rather than at accept time is required, not tidier: a config reload can change
a quest's requirements after a player accepted it, and the stored `QuestData` holds its own copy of
them. See §6 for where the call goes.

## 3. Client: the click seam that was half-wired

`QuestMenu.createQuestElement` already registers `MouseLeftClickEvent` to record
`nodePressPos`, and already declares `NODE_CLICK_TOLERANCE` with a javadoc describing a
press-versus-pan test, and already imports `MouseLeftReleaseEvent`. The release handler was
never written. That is where the accept goes.

On `MouseLeftReleaseEvent`, if the cursor travelled more than `NODE_CLICK_TOLERANCE` from
`nodePressPos` the gesture was a pan of the graph, not a click — bail. Otherwise, if the node's
state is `AVAILABLE`, send `QuestClaimPayload(branchId, questId)`.

`QuestMenu` does not currently know its branch id. `openBranch` is the one place that knows
which branch is open, so it records the id there and the node factory closes over the field. The
server verifies the pair anyway (§1 step 3), so a wrong branch id costs a rejection, not a
wrong quest.

`QuestHelpElement.startQuestText` is already enabled exactly when the hovered node is
`AVAILABLE` (`QuestMenu:501`), so the affordance the player is being told about already matches
the state that accepts.

### The `accepted` flag

`QuestMenuPayload.QuestData` gains one boolean:

```java
/** Whether the player has taken this quest. Resolved server-side from PlayerQuestStore. */
private boolean accepted;
```

The server sets it in `QuestMenu.toQuestData`, which already reads the store for the
requirement context, so it costs one `isPresent()`.

Without it the client cannot tell an accepted quest from an available one: `stateOf` derives
state purely from `isCompleted()` plus parents, so after the re-push an accepted, unfinished
quest would still read `AVAILABLE` and offer a second click that the server rejects. The flag is
mandatory, not cosmetic.

`QuestMenu.stateOf` becomes:

| Condition | State |
|---|---|
| `isCompleted()` | `MAXED` |
| `accepted` | `PARTIAL` |
| all parents completed | `AVAILABLE` |
| otherwise | `LOCKED` |

Accepted is checked before the parents test; an accepted quest's parents are completed by
construction, so the two orders agree, but checking it first keeps the table readable.

This is finishing intended work rather than adding new work. `PARTIAL` already exists in
`GraphNodeState`, `isTaken()` already covers it, and `feedPathFinder`'s javadoc already claims
"isTaken() covers PARTIAL as well as MAXED, so a half-done node anchors a chain exactly like a
finished one" — a claim that is false today because `stateOf` can never return `PARTIAL`.

`QuestListElement.questRow` gains a third glyph for the accepted case, alongside the existing
completed (§a) and not-completed (§c) marks.

## 4. Server re-push

`ClaimQuestPayloadListener` switches on the `ClaimResult`: on `ACCEPTED` it calls
`questMenu.open(player, payload.getBranchId())`, keeping the player on the same branch; on
anything else it sends the matching message and does nothing else.

One payload refreshes everything that depends on acceptance, because it is the only channel that
carries the `accepted` flag: node states, list glyphs, and the path chain anchors. The menu stays
open so the player can take the next quest in the tree.

It does **not** move the branch summary's `completed/total` figure: that is derived from
`QuestData#isCompleted()`, not from acceptance, so it only changes when a quest is finished.
`QuestMenuPayload.QuestBranch` itself carries no count — the client computes the figure.

Until Task 8 lands, the client discards the flag, so an accepted claim changes nothing on screen
and the node still offers the click. The branch is only shippable at or after Task 8.

`setPayload` clears the graph and replays the open animation. Accepted as a cosmetic cost; if
it proves annoying it is one flag on `setPayload` later, not a design change.

Rejected claims do **not** re-push. Nothing changed, so there is nothing to refresh.

## 5. `QuestHudProvider` becomes a view of the store

The HUD no longer computes availability at all. With accepted-only-and-not-completed as the
rule, the parent-completion machinery has no remaining consumer in this class.

New shape:

1. Build a quest-id → first-appearance index from the quest config, so ordering is stable.
2. Take the ids in `PlayerQuestStore`, sort them by that index, drop any whose definition no
   longer exists in config.
3. For each, build the requirement rows exactly as today (`sortedById` over
   `definition.getRequirements()`, each projected by `toRow`).
4. Drop the quest if its rows are all at progress ≥ 1 — the existing private
   `QuestHudProvider.isCompleted(List<Requirement>)`, kept as is. Note this is a different method
   from §2's `QuestService.isCompleted`: this one reads already-resolved rows, that one resolves
   them. Two classes, two jobs.

Removed: `select`, `parentsByQuest`, `configOrder`, `displayNamesByQuest` as a separate map, and
the `completed`-set computation. Retained unchanged: `BY_ID_NULLS_LAST`, `sortedById`, `toRow`,
`hasTarget`, and their javadocs — they are still correct and still needed.

### Ordering is load-bearing

`PlayerQuestStore.quests` is a `HashMap`, and `QuestHudPayload` is compared by value to decide
whether to ship `sim:update-hud`. A non-deterministic iteration order would make the payload
compare unequal to an identical previous snapshot and re-send on **every 20-tick poll, for every
online player**. Sorting by config appearance order is what prevents that, and it also keeps the
HUD's quest order stable as the player accepts things.

### Missing definition is skipped silently

A stored quest whose definition has been deleted from config is skipped with no log. The HUD is
polled 20 times a second per player; warning there would spam the log once per player per tick.
`QuestService.normalizeQuests` already warns about exactly this case once, at load.

## 6. Persistence

`PlayerQuestStoreDocument.from` / `to` are implemented over the existing `QuestDocument`, which
already converts `id` and `requirementsProgress` in both directions. `from` maps the store's
values to documents; `to` maps them back, tolerating a null `quests` set so a document written
before this field existed loads as an empty store rather than throwing.

`QuestDocument` deliberately persists only `id` and `requirementsProgress` — requirements and
rewards are config, re-read on load.

`QuestService.normalizeQuests(player)` is called from
`SimulatorPlayerInitializer.initializeData`, immediately beside the existing
`battlePassService.resetPlayerQuests(simulatorPlayer)` call, so a loaded quest has its
requirements and rewards re-attached from the current config before anything reads them.

**This widens the `SimulatorPlayerInitializer` constructor with a `QuestService` parameter, and
that is a breaking change for downstream subclasses.** The class is abstract with no subclass in
this repository — `SimulatorModule` only holds a `protected SimulatorPlayerInitializer<?>` field
and declares `protected abstract getPlayerInitializer()`, so the game module constructs it — and
the constructor already takes twenty parameters, making it the established place for exactly this
kind of dependency. No `SimulatorModule` change is needed for the wiring: it already exposes a
`protected QuestService questService` field, so a downstream subclass passes that straight
through in its own `super(...)` call. The alternative, calling from
`PlayerDataLoadEventListener`, would put a feature service into the generic player load path,
which is worse layering. Flagged here so the cost is visible rather than a surprise.

## Data flow summary

| Step | Reads | Writes |
|---|---|---|
| `claim` | quest config, branch gate, `PlayerQuestStore` | `PlayerQuestStore.quests` |
| `QuestMenu.open` | quest config, `PlayerQuestStore` | nothing; sends `sim:quest-open` |
| `QuestHudProvider.snapshot` | quest config, `PlayerQuestStore` | nothing; polled, sent on change |
| `normalizeQuests` | quest config, `PlayerQuestStore` | `QuestData.requirements`, `QuestData.rewards` |
| document `write` / `read` | `PlayerQuestStore` | Mongo document |

## Error handling

| Situation | Behaviour |
|---|---|
| Unknown / null branch id | `UNKNOWN_BRANCH`; log, message to player |
| Branch gate not met | `BRANCH_LOCKED`; log, message to player |
| Branch gate throws `IllegalStateException` | `BRANCH_LOCKED`; log a warning |
| Quest id not in that branch | `NOT_IN_BRANCH`; log, message to player |
| Quest already accepted | `ALREADY_ACCEPTED`; log, message to player |
| A parent is not completed, or its id dangles | `PARENT_INCOMPLETE`; log, message to player |
| Stored quest's definition deleted from config | skipped by the HUD, silently; warned once by `normalizeQuests` |
| Requirement with null or zero target | reported as no progress; existing `hasTarget` behaviour |
| Requirement with null id | sorted last, kept visible; existing `BY_ID_NULLS_LAST` behaviour |

Nothing on the claim path throws out of the listener. `claim` itself throws nothing for any
`ClaimResult`, and the one exception it does catch — a mis-typed branch gate — becomes
`BRANCH_LOCKED`.

## Testing

`plugin`'s unit suites come back. The test source set was never removed — `plugin/build.gradle.kts`
still wires JUnit 5.10.2, `useJUnitPlatform()`, and the log4j test dependencies. What `4aeb005`
removed was five suites re-added after `6035e59` deliberately emptied the directory, on the grounds
that they were "not the shape this module settled on". Restoring them is a shape decision, not a
capability one, and it is in scope here because `QuestService.claim` is the highest-value thing in
this change to test.

### What makes `claim` testable

Checked against the code rather than assumed:

- `RequirementService` has a **public no-arg constructor** and a public `registerHandler`, so a
  test builds a real instance and registers a handler whose completion answer it controls. This is
  the seam — `findHandler` dispatches on the runtime types of context and requirement, so a
  test-only `Requirement` subclass plus a matching handler is enough to drive every branch-gate and
  parent-completion path.
- `SimulatorPlayer` is abstract but its state is plain fields; `questStore` is initialised inline.
  A test subclass constructed with a bare `UUID` never touches Bukkit. This is why `claim` returns
  a result rather than sending a message — see §1.
- `ConfigSupplier` is **not** a functional interface. `javap` on `dev.matswuuu.config:core` shows
  two abstract methods, `get()` and `onReload(Consumer, Consumer)`, so a test fixture implements
  both with an anonymous class; `get()` returns a hand-built `QuestConfig` and `onReload` is a
  no-op. A lambda will not compile here.

### Suites

- **`plugin` — `QuestServiceClaimTest`.** The rejection matrix, asserting the specific
  `ClaimResult`: `UNKNOWN_BRANCH` (including a null branch id), `BRANCH_LOCKED`,
  `NOT_IN_BRANCH` (a real quest id belonging to a different branch), `ALREADY_ACCEPTED`,
  `PARENT_INCOMPLETE` (parent accepted but unfinished), `PARENT_INCOMPLETE` (dangling parent id),
  and `ACCEPTED` with the resulting `QuestData` checked for id, requirements and rewards.
  Also: a branch with no requirements is open to everyone, and a gate whose handler throws
  `IllegalStateException` yields `BRANCH_LOCKED` rather than propagating.
- **`plugin` — `QuestServiceCompletionTest`** (or the same file): `isCompleted` is true only when
  every requirement is met, and vacuously true for a quest with none.
- **`plugin` — `QuestHudProviderTest`.** The ordering guarantee, since it is the one whose failure
  is silent and permanent: two snapshots built from the same store compare equal, so the 20-tick
  poll stops re-sending. And a store whose iteration order differs from config order still yields
  config order.
- **`plugin` — `QuestStoreDocumentTest`.** `PlayerQuestStoreDocument` round trip, and that a
  document with a null `quests` set loads as an empty store rather than throwing.
- **`plugin` — `QuestRequirementDelegateListenerTest`.** Progress lands under the requirement id,
  which is the defect from §2 and the one whose regression is invisible from the UI.
- **`mod` — `QuestListElementTest`, extended.** `QuestMenu.resolveStates`: the four-row table in
  §3, including that `accepted` beats the parents test and that a dangling parent id yields
  `LOCKED`.
- **`commons` — `QuestMenuPayloadTest`.** `QuestData` round trip with the new `accepted` field, and
  the serialized shape, following `QuestHudPayloadTest`'s style.

## Out of scope

- **Reward claiming.** Completing a quest does not grant its rewards. The HUD drops completed
  quests and nothing announces the completion; granting rewards and firing a completion event is
  a follow-up.
- **Suppress the re-push open animation.**
- **Configurable HUD settings.**
- **EXCLUDED / AFFORDABLE node states.** `GraphNodeState` carries them for other consumers;
  nothing in the quest feature produces them.
- **Restoring the five suites `4aeb005` deleted.** Those covered game objects, the Jackson mapper,
  stat enrichment, HUD collection and the rebirth store — unrelated to quests, and untouched here.
  What comes back is quest coverage (§Testing).

## Files

**`commons`**
- `quest/payload/QuestMenuPayload.java` — `QuestData.accepted`

**`plugin`**
- `quest/QuestService.java` — `claim(...)` returning `ClaimResult`, nested `ClaimResult` enum,
  `isCompleted(player, quest)`; lift the branch gate out of `QuestMenu`; fix `normalizeQuest`'s
  rewards self-assignment; drop the unused `rewardService` parameter
- `quest/QuestMenu.java` — delegate the branch gate to `QuestService`; set `accepted` in
  `toQuestData`
- `quest/QuestHudProvider.java` — store-driven `snapshot`, `select` removed
- `quest/listener/ClaimQuestPayloadListener.java` — switch on `ClaimResult`, message, re-push
- `quest/QuestRequirementDelegateListener.java` — key progress by requirement id
- `quest/persistent/PlayerQuestStoreDocument.java` — implement `from` / `to`
- `player/SimulatorPlayerInitializer.java` — call `normalizeQuests`; new constructor parameter
  (consumed by downstream `getPlayerInitializer()` implementations, not by `SimulatorModule`)
- `SimulatorModule.java` — drop `rewardService` from the `QuestService` construction

**`mod`**
- `quest/QuestMenu.java` — release handler, branch id field, `stateOf` table
- `quest/QuestListElement.java` — accepted glyph

**tests**
- `plugin/src/test/.../quest/QuestServiceClaimTest.java` — the `ClaimResult` matrix
- `plugin/src/test/.../quest/QuestHudProviderTest.java` — ordering / payload equality
- `plugin/src/test/.../quest/QuestStoreDocumentTest.java` — document round trip, null-set tolerance
- `plugin/src/test/.../quest/QuestRequirementDelegateListenerTest.java` — progress key
- `plugin/src/test/.../quest/ClaimTestFixture.java` — the shared anonymous `ConfigSupplier`,
  `SimulatorPlayer` subclass and `RequirementService` + test handler setup
- `mod/src/test/.../quest/QuestListElementTest.java` — extended with `resolveStates`
- `commons/src/test/.../quest/payload/QuestMenuPayloadTest.java` — `accepted` round trip