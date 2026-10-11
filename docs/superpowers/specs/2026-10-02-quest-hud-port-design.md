# Quest HUD Port — Design

Date: 2026-10-02
Status: Approved (scope A)
Source: `~/IdeaProjects/cristalix/beeswarm` — `beeswarm-mod-ui` quest HUD

## Goal

Port beeswarm's quest HUD (a top-right stack of quest cards, each with per-requirement
progress bars) into `simulator-core`, adapted to this repo's quest model, DTOs, lifecycle,
and UI conventions, and wire it end to end so the server drives it.

## Scope

**In scope (scope A):**

- Adapt the three copied HUD element classes to simulator-core's DTOs, conventions, and Java 8.
- A new `QuestHudPayload` shared DTO.
- A server-side data provider that publishes HUD-visible quests.
- Client registration, lifecycle, and rendering.
- Pin / collapse with client-local persistence.
- Notification-driven visibility arbitration for the top-right corner.

**Explicitly out of scope:**

- **Reviving the quest progress pipeline.** Per-quest progress is never stored and the
  `QuestRequirementDelegateListener` never fires (see
  [Known limitation](#known-limitation-per-quest-progress-is-never-stored)). Out of scope here. Note
  this does **not** mean the HUD reads all zeros — see that section; several requirement types read
  global player state and will show real progress.
- Reward claiming. `ClaimQuestPayloadListener` is already commented out upstream; completed
  quests self-evict from the HUD under the available-only rule, so no completion event is needed.
- Configurable HUD settings (position, spacing, colours). Hardcoded to match beeswarm.

## Known limitation: per-quest progress is never stored

Discovered while mapping the server side. Three chained defects, all pre-existing and none
introduced or fixed by this work:

1. **No quest is ever created for a player.** `new QuestData()` appears once in `plugin`, inside
   `QuestDocument.to()` (the deserializer). Nothing writes a `QuestDocument`, so
   `PlayerQuestStore.quests` is always empty.
2. **`QuestService.normalizeQuests()` has no callers.** It iterates `questStore.getQuests().values()`
   to attach requirements and rewards from config — over an always-empty map. It also contains
   a no-op `questData.setRewards(questData.getRewards())` where `questDefinition.getRewards()`
   was clearly intended.
3. **`QuestRequirementDelegateListener` never fires, and would write the wrong key.**
   `getRequirements()` returns requirements from the empty store, so `addProgress` is never
   called. When called, it passes the quest id where the requirement id is expected:

   ```java
   // QuestRequirementDelegateListener:41 — passes the QUEST id
   questData.addProgress(quest.getId(), count);
   // but QuestRequirementContext.HANDLER.getCompleted reads the REQUIREMENT id
   quest.getRequirementsProgress().getOrDefault(requirement.getId(), BigNumber.ZERO);
   ```

   The sibling feature is correct: `GuideRequirementDelegateListener:36` passes `requirement.getId()`.

Consequence: nothing ever *stores* per-quest progress, and the delegate never fires.

**This does not mean the quest menu reads 0% everywhere.** Reading progress goes through
`RequirementService.getRequirementsData(context, requirements)`, which resolves each requirement
through `findHandler` to a concrete handler — not to `QuestRequirementContext.HANDLER`, which is
only ever registered as a delegate (`addDelegate(...)`, `SimulatorModule:683` onward) and whose
`getRequired` deliberately throws `UnsupportedOperationException`.

So the value depends on the requirement type:

- Handlers that **override** `getCompleted` read global player state — `ResourceRequirementHandler`
  returns `target.getResource(...)`, `RebirthRequirementHandler` the rebirth stat. These produce
  **real, non-zero progress**.
- Handlers routed through `AbstractRequirementHandler.getCompleted` fall to the delegate, and for a
  quest context that is `QuestRequirementContext.HANDLER.getCompleted`, which reads the
  unpopulated `PlayerQuestStore`. These read **zero**.

An earlier draft of this spec claimed the HUD would render 0% on every requirement. That was wrong:
it assumed the dead store was the only read path. The HUD in fact calls the same
`getRequirementsData` the quest menu already calls, so it renders whatever that call returns — a mix
of real global-state progress and zeros, decided per requirement type.

The three defects above are still real and still worth fixing. They are just not a prerequisite for
the HUD displaying something meaningful.

## Architecture

Three layers, following the repo's existing split.

```
[plugin]  HudService.registerDataProvider("quest-hud", player -> snapshot(player))
             |  polled every 20 ticks (SimulatorModule:671), sent on change as sim:update-hud
             v
[commons] (nothing — see below)
             |
             v
         UpdateHudPayload { Map<String, JsonElement> data }
             ⚠ DUPLICATED, not in :commons: mod has Map<String,JsonElement>,
               plugin has Map<String,Object>. No compiler-checked link across the
               boundary — a shape change breaks at runtime only. Hoisting it into
               :commons is trivial (both already api it) and is a follow-up ticket.
             |
             v
[mod]     HudService.registerHudUpdater("quest-hud", QuestHudPayload.class, payload -> ...)
             |
             v
         QuestMenuManager (Bean)
             |
             v
         QuestHud  ->  QuestHudElement  ->  QuestHudRequirementElement
```

### Why reuse the generic HUD registry

`plugin/.../player/hud/HudService` already provides `registerDataProvider(String, Function)`,
change-detecting diffing, and a 20-tick poll wired at `SimulatorModule:671`. `mod`'s
`HudService` already provides `registerHudUpdater(String, Class, Consumer)` with Gson
deserialization. Reusing both avoids inventing a channel, a server push timer, and a
client listener for a feature that already has all three.

**Critical coupling:** `mod`'s `HudService.invokeUpdater` throws
`IllegalStateException("No hud updater found for " + id)` for any unrecognised key. No providers
exist today, so the diff never reports a change and no payload is ever sent — the throw cannot
fire today. The moment the server provider is registered, **every** `sim:update-hud` payload
demands a matching `registerHudUpdater` on the client. The two sides must land in the same
change; a server-only half throws on the client every tick.

## Payload

`commons/src/main/java/dev/matswuuu/simulator/quest/payload/QuestHudPayload.java`

```java
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestHudPayload {

    /**
     * Field name inside the `sim:update-hud` payload's data map, not a message channel, so it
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

The row carries no `BigNumber`, and that is load-bearing rather than incidental. `BigNumber` declares only
`equals(BigNumber)` and `equals(double)` — both *overloads*, with no `equals(Object)` and no `hashCode()` —
so it has identity equality. The server's `record Cache(Map<String,Object>).equals` gate is a value-wise
comparison, so a payload containing a `BigNumber` would report "changed" on **every 20-tick poll for every
player**. The wire instead carries `displayName`, `progress`, and the preformatted `progressText`; the
colourised line is produced once server-side by `RequirementData.getProgressText()` rather than per client
render. `RequirementData` itself is untouched and still used by the quest menu.

### `RequirementData` carries no requirement id

`RequirementData` exposes `description`, `required`, `completed`, `progress` — but not the
config-level `Requirement#getId()`. So the client has no stable key with which to match a
requirement across two payloads.

Adding an `id` field to `RequirementData` was rejected: it is shared by five payloads
(`OpenGuideMenuPayload`, `QuestMenuPayload`, `OpenRebirthMenuPayload`, `RequestWorldDataPayload`,
and itself), so the change would ripple into the guide, rebirth, and world features.

Instead the server emits each quest's requirements **sorted by requirement id**, and the client
matches by index. Sorting is what makes the order deterministic: `QuestDefinition.requirements` is a
`Set<Requirement>`, and `docs/architecture.md` forbids relying on iteration order of an unordered
collection. With the sort in place the index pairing is stable across payloads, and requirements
are static per quest (they come from config), so a changed count means a changed quest definition —
which triggers a card rebuild rather than a mispairing.

## Server side

### Visible-quest selection

Only quests that are **available** appear: parents complete, quest not itself complete.
This mirrors mod-side `resolveStates` / `GraphNodeState` (`AVAILABLE` vs `MAXED`), but is computed
server-side so the HUD is authoritative-driven.

`plugin/src/main/java/dev/matswuuu/simulator/quest/QuestHudProvider.java`

```java
public class QuestHudProvider {

    private final QuestService questService;
    private final RequirementService requirementService;

    public QuestHudPayload snapshot(SimulatorPlayer player) { /* ... */ }
}
```

Selection needs two passes, because a quest's availability depends on its parents' progress:

1. For every quest in `questService.getQuestBranches()`, build its `List<RequirementData>` from
   `definition.getRequirements()` **sorted by `Requirement::getId`**, mapping each through
   `requirementService.getRequirementsData(context, requirement)` — the same call
   `QuestMenu.toQuestData` makes. Record `isCompleted = all progress >= 1` per quest.
2. Select quests where `!isCompleted` and every parent id resolves to a completed quest.
3. Emit in config order (branches in declaration order, quests in declaration order). Ordering is
   load-bearing: `docs/architecture.md` forbids relying on map iteration order without an ordered
   collection, and `QuestMenu.open` already pins `LinkedHashMap::new`.

A quest whose parents are absent from the config is treated as unsatisfied, not satisfied — a
dangling parent id must not make a quest appear available.

Completion is computed exactly as `QuestMenuPayload.QuestData.isCompleted()` computes it, so the
HUD and the menu can never disagree about whether a quest is done. That includes the vacuous case:
an empty requirement list is **complete**, so such a quest is excluded. It cannot arise from config
— `QuestDefinition.requirements` is `@NotEmpty` — but mirroring the rule keeps the two views
consistent by construction.

The selection is written as a pure static function over plain data so it is unit-testable:

```java
static List<QuestHudPayload.Quest> select(Map<String, List<QuestHudPayload.Requirement>> requirementsByQuest,
                                          Map<String, String> displayNamesByQuest,
                                          Map<String, List<String>> parentsByQuest,
                                          List<String> configOrder)
```

### Registration

At `SimulatorModule`, beside the existing `new HudService(messageService)` and `registerDataProvider`
call sites (~line 670):

```java
this.questHudProvider = new QuestHudProvider(questService, requirementService);
this.hudService.registerDataProvider(
        QuestHudPayload.KEY, player -> questHudProvider.snapshot(player));
```

`registerDataProvider` is generic over `<T extends SimulatorPlayer>`; the existing 20-tick poll
calls it with a `SimulatorPlayer`, so no cast gymnastics are needed at the call site.

## Client side

### Element classes

`mod/src/main/java/dev/matswuuu/simulator/quest/hud/` — the three files already staged in the
working tree, adapted. They are currently a verbatim copy from beeswarm and do not compile.

**`QuestHud`** (from beeswarm's `QuestHudLayout`) — `VerticalLayout`, root of the HUD.
Top-right, `setPos(new V3(-16, 16))`, `setOriginAndAlign(Relative.TOP_RIGHT)`, and a
`SocialsUpdateStateEvent` handler shifting `posX` to `-80` while the socials menu is open.
Owns a `Map<String, QuestHudElement>`. Exposes `apply(QuestHudPayload, QuestHudState)`, which reconciles
the rendered cards against a snapshot by quest id — adding, removing, refreshing titles, refreshing
requirement rows, and re-applying pin and collapse; plus `clear()`, `setSuppressed(boolean)`,
`setRevealHidden(boolean)` and `isRevealHidden()`.

**The reveal-hidden control is what makes unpin reversible.** `setPinned(false)` sets
`setEnabled(false)`, and a disabled EngineX element neither renders nor dispatches clicks — so a hidden
card's own unpin glyph is unreachable. Since the hidden set is persisted, unpin without a reveal path is a
one-way door whose state outlives the session. The HUD root therefore carries one glyph, `\uE3FE` /
`\uE3F2` with tooltips `Показать откреплённые задания` / `Скрыть откреплённые задания`, enabled only
while something is actually hidden. Beeswart avoided this by putting re-pin on its quest menu; this repo's
`QuestMenu` is an 847-line graph canvas with no pin surface, and this port is scoped to the HUD, so the
affordance lives on the HUD instead.

**`QuestHudElement`** — one card per quest. `VerticalLayout` with `inset 14`, `spacing 14`,
`carveSize 2`, `Palette.BLACK_62`. Header is a `Container` of a title `Text` (left-aligned) plus a
right-aligned `HorizontalLayout` holding the collapse toggle and the unpin glyph. Below it a
`VerticalLayout` of `QuestHudRequirementElement`.

**`QuestHudRequirementElement`** — one row per requirement: description text, a `ProgressBar`
(280x8, carveSize 2, `Palette.GREEN` fill, `Relative.BOTTOM`), and the completion line.

### Adaptations required

Each of these is a divergence forced by simulator-core, not a preference:

| beeswarm | simulator-core | Reason |
|---|---|---|
| `import dev.matswuuu.beeswarm.data.quest.QuestData` | `QuestHudPayload.Quest` | no beeswarm dependency exists |
| `QuestService` (sprukkit `Manager`) | `QuestMenuManager` (`Bean`) | different client lifecycle |
| `var` | `lombok.var` | `:mod` is Java 8; `var` is Java 10+ and a hard error |
| `setTooltip(text, true)` | `setTooltip(text)` | the boolean is `isTooltipChatScreenOnly`; `true` hides the tooltip outside the chat screen |
| `NumberTextFormatter.newText(...)` | `new Text(...)` | no `NumberTextFormatter` here |
| `I18n.of(template, required, name)` | `RequirementData.getProgressText()` | no i18n key system in `dev.matswuuu.simulator` |
| `I18N.BEESWARM_QUEST_HUD_*` | Russian literals | beeswarm's generated constants class has no counterpart |
| `I18NPattern.QUEST_LOCALIZED_NAME_PATTERN` | `quest.getDisplayName()` | display name is server-supplied and already localized per profile; re-deriving from an id is worse |
| `String.format("num(%s)/num(%s)", ...)` | `requirement.getProgressText()` | reuses existing formatting |
| `Overlay.add(...)` in constructor | deferred via `Enginex.getMinecraft().execute(...)` | constructor-time add races the render context; `HudService` and `MainHud` already use the deferred form |
| `no null guards` on `pin`/`collapse`/`expand` | null-guarded | beeswarm NPEs when payloads arrive out of order |
| `updateProgress(Map<String, Double>)` keyed by requirement id | `update(List<RequirementData>)`, matched by index | `RequirementData` carries no requirement id — see [`RequirementData` carries no requirement id](#requirementdata-carries-no-requirement-id) |
| `completed / required` unguarded | guarded against `required <= 0` | division by zero yields `NaN`, which `ProgressBar`'s clamp does not sanitize |

Glyphs and tooltips become Russian literals, matching the repo's dominant convention
(`QuestInfoModal` uses `"Требования"` / `"Награды за выполнение"`, `SimulatorMod.registerBinds`
uses `"Инвентарь"` etc.):

- collapse toggle `\uE0DB`, tooltip `Скрыть требования`
- expand toggle `\uE40D`, tooltip `Показать требования`
- unpin `\uE0EC`, tooltip `Открепить задание`

### QuestMenuManager

`mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java`, a `Bean` registered in
`SimulatorMod.registerBeans()`. It owns both halves of the quest client UI — the menu, which is
opened on demand, and the HUD, which is always resident. One bean rather than two: both are driven by
the same server snapshot and both answer to the same feature, so a second owner would have split a
lifecycle that is already shared. The `quest.hud` package still separates the elements from their
lifecycle owner, not two owners from each other.

- owns a single `QuestMenu` instance and a single `QuestHud` instance
- `init()`:
  - registers the `QuestMenuPayload.OPEN_MENU` listener
  - reads pin/collapse state from `SimulatorMod.get().getData()`
  - registers the HUD updater via `Mod.get().getBean(HudService.class).registerHudUpdater(...)`
  - subscribes to notification visibility (below)
  - `Enginex.getMinecraft().execute(() -> Overlay.add(questHud))`
- `destroy()`:
  - writes pin/collapse state back to `SimulatorMod.get().getData()`
  - `Overlay.remove(questHud)`

`Mod.asyncOnLoad()` runs `registerBeans()` to completion before any `init()`, so
`Mod.get().getBean(...)` is safe from inside `init()` despite `initBeans()` iterating an
unordered `HashMap`.

Payload handling reconciles the incoming quest list against the rendered cards:

- **By quest id.** A quest not currently rendered gets a new card; a card whose quest is absent
  from the payload is removed. This covers quest completion, config reload, and branch changes.
- **By requirement index, within a card.** If the card's requirement count matches the payload's,
  each row updates in place — progress bar and completion text — which preserves element identity
  and lets `ProgressBar` animate rather than snap. If the count differs, the card is rebuilt,
  because that means the quest's requirements changed.

A card is never enabled until the payload supplies it, so pin/collapse state cannot be applied to a
quest that does not exist yet, and no ordering of payloads can produce a null dereference.

### Pin and collapse state

Client-local, persisted in `Mod.get().getData()` — the same store `NotificationService` uses for
`notificationHistory`. Pin and collapse are presentation state, not game state, so this does not
make the client authoritative over gameplay; the server still owns all quest content.

```json
{
  "questHud": {
    "hidden": ["quest-id"],
    "collapsed": ["other-quest-id"]
  }
}
```

Two string arrays, keyed by quest id — simpler than beeswarm's `Multimap<String, QuestElementState>`
and equivalent for a two-valued enum. A quest absent from `hidden` is pinned; a quest absent from
`collapsed` is expanded.

Because `QuestHud` never enables a card until a payload supplies it, a quest that is hidden
stays hidden when it reappears, and a newly available quest is pinned by default.

## Notification interaction

`NotificationService` owns the top-right corner (`PostOverlay`, `Relative.TOP_RIGHT`, `V3(0, 16)`),
which renders above `Overlay` — so leaving both visible would draw toasts on top of quest cards.

Rule: **the quest HUD is hidden while any notification is showing, and restored when the last one
is gone.** The corner is used exclusively, which avoids any positional coupling between the two.

`NotificationService` gains a visibility hook. `updateContainerVisibility()` already computes the
answer every `GameTickPre`; the new code publishes it only on change:

```java
private final List<Consumer<Boolean>> visibilityListeners = new ArrayList<>();
private boolean notificationsVisible;

public void addVisibilityListener(Consumer<Boolean> listener) {
    visibilityListeners.add(listener);
    listener.accept(notificationsVisible);
}
```

In `updateContainerVisibility()`, after computing `visible`, fire the listeners if it differs from
the previous value. Firing only on change matters — otherwise every subscriber is invoked 20 times
a second.

The existing implementation has two early-return paths that affect this:

- It returns early when the socials menu is open, leaving state unchanged. Correct — the quest HUD
  applies its own `SocialsUpdateStateEvent` offset and does not depend on this signal.
- A toast child is removed from `notificationContainer` only after its hide animation completes
  (`Animation.onComplete` → `removeChild`). So "no notifications left" is detected on the tick
  after the last toast finishes animating out. That matches the intended semantics: the quest HUD
  returns once the corner is actually clear.

`QuestMenuManager.init()` subscribes via `addVisibilityListener` and toggles the HUD. The
subscription is order-independent because the hook replays current state on registration.

## Cleanups

The HUD originally shipped as a separate `QuestHudService` bean and was later folded into
`QuestMenuManager`; the file is gone and the merged bean owns pin/collapse, the reveal glyph, the
snapshot reconciliation and both lifecycles. The `quest.hud` package split is unchanged and still
means elements versus their lifecycle owner. Separately, at the time this spec was written the
working tree held an uncommitted scratch version of `QuestMenuManager` calling `new QuestHud()` and
four dead `pin`/`unpin`/`collapse`/`expand` privates that referenced `questMenu.pin(...)` /
`questMenu.unpin(...)` — methods that do not exist on this repo's `QuestMenu`. That scratch was
never committed, so `HEAD` was already clean and the file was absent from this branch's diff; the
real implementation lives in the `quest.hud` package and leaves `QuestMenu` untouched.

## Testing

Plain JUnit 5 with no mocking framework — none is present in the repo, and EngineX elements need a
live render context. Both `mod` and `plugin` already configure `junit-jupiter:5.10.2` with
`useJUnitPlatform()`.

The established pattern is to extract pure logic into a static package-private method purely so it
can be tested: `QuestListElement.initialBranchIndex` exists for exactly this reason, with eight
tests and no mocks.

**`plugin` — `QuestHudProviderTest`** against the provider's pure logic. `snapshot(...)` itself takes
a live `SimulatorPlayer` and cannot be unit-tested, so all branching is factored into a
package-private static that operates on plain maps:

- a quest with no parents and no completed requirements is selected
- a quest whose requirements are all complete is excluded
- a quest whose parents are incomplete is excluded
- a quest with multiple parents needs all of them complete
- a quest with a dangling parent id is excluded
- config order is preserved in the output
- an empty requirement list counts as complete and is excluded, matching `isCompleted()`
- the exact `progress >= 1` boundary is inclusive
- requirements are emitted sorted by requirement id

**`mod` — `QuestHudStateTest`** against pin/collapse resolution:

- a quest absent from `hidden` is pinned
- a quest present in `hidden` is unpinned
- a quest absent from `collapsed` is expanded
- `hidden` and `collapsed` are independent
- unknown ids in the persisted state do not break resolution
- malformed or absent `questHud` state falls back to pinned-and-expanded

## Verification

`:mod`, `:commons`, and `:plugin` are **not** covered by `.gitlab-ci.yml` (it builds and tests only
`:event-service`, `:booster-service`, `:bot-service`, `:queue-plugin`), so nothing upstream would
catch a break here. Verification is local and explicit:

```bash
./gradlew :commons:compileJava :mod:compileJava :plugin:compileJava
./gradlew :mod:test :plugin:test
```

Baseline: `:mod:compileJava` currently **fails** with 30 errors, all rooted in the unresolved
`dev.matswuuu.beeswarm` package. A green `:mod:compileJava` is the primary gate that this port is
complete.

## Risks

| Risk | Detail | Mitigation |
|---|---|---|
| Split-side deployment | Server provider without client updater throws client-side every tick | Both sides land in one change |
| Mixed progress values | Per-quest progress is never stored, so some requirement types read zero while others read global state | Documented above; the HUD and the quest menu share one `getRequirementsData` call, so they cannot disagree |
| Tooltip regression | beeswarm's `setTooltip(t, true)` hides tooltips outside chat | One-arg `setTooltip` |
| `Overlay.add` timing | Constructor-time add races render-context creation | Deferred through `Enginex.getMinecraft().execute(...)` |
| Out-of-order payloads | beeswarm NPEs when a quest is pinned before it is added | Null guards plus id-keyed reconciliation |
| Division by zero | `required == 0` yields `NaN`; `ProgressBar` does not sanitize it | Guard before dividing |
| No i18n | beeswarm's 6 keys have no counterpart here | Russian literals, matching repo convention |
| **The card stack has no vertical budget** | A requirement row is 60px (16 name + 10 + 8 bar + 10 + 16 completion), a card is `58 + 60n`, and the stack adds 16 for the reveal glyph at y=16. A 3-requirement quest is a 238px card; a 1080p client at GUI scale 4 has a 270px logical screen, at scale 5 only 240px. `VerticalLayout` has no scissor, so nothing clips — it simply runs off the bottom. **A single quest with several requirements overflows; this is more likely than "many available quests."** | Accepted for this port, documented here with the arithmetic rather than tuned blind: no quest config exists in this repo, so real requirement counts are unknown, and adjusting spacing or adding a `ScrollView` without being able to see the render risks making it worse. **Top item to check during smoke testing.** A cap on rows per card, or a `ScrollView` wrapper, is the follow-up if it bites. |