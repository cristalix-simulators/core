# Quest Menu Tutorial Hints — Design

Date: 2026-10-27
Status: approved
Modules touched: `commons`, `mod`
Size: small change

## Goal

The first time a player opens the quest menu, three dimmed hints walk them through it:

1. **View quests** — highlight the left branch/quest panel.
2. **Take a quest** — highlight the first `AVAILABLE` node of the open branch and say that a
   left-click takes it.
3. **View details** — highlight a node and say that a right-click opens its requirements and
   rewards.

The sequence replays from the "?" button, and the server can trigger it from a guide stage.
The shop (`shop-menu`) and loot-box (`loot-box`) menus already use this machinery; this brings
the quest menu in line with them.

## Decisions

These were settled with the requester before this document was written.

| Question | Decision |
|---|---|
| What do the hints cover? | The three steps above, in that order. |
| Do the hints point at the actual first available quest? | Yes. This is why the hint element gains a follow mode instead of only stable anchors. |
| When does it play? | Automatically on the first open with at least one available node; afterwards only via the "?" button or a server hint. |
| Is the guide config changed here? | No. The mod registers a `quest-menu` hint handler so the separate `simulators/configs` repo can opt in; that config edit is a follow-up. |
| Is a Wada tutorial topic required? | No. The sequence id is `quest-menu`; `TutorialManager` only requests `w3:menu:tt:try:open`, so a missing topic means no topic modal opens while the bubble sequence still runs. |

## Approaches considered

- **A. Follow-mode hints (chosen).** Add an external-target mode to `UIHintElement` that tracks
  the target's absolute box instead of re-parenting it, then point all three hints at the real
  elements. Works with the graph's pan and zoom.
- **B. Stable anchors only.** Point at the panel, the graph viewport and the help legend.
  Simpler, no shared-code change, but does not show *the* first available quest.
- **C. No dimmed walkthrough.** A pulsing ring on the first available node plus extra help
  legend lines. Cheapest, but unlike the other menus and not replayable.

B and C were dropped because the requester asked for "show first available" and for the
existing tutorial-hint UX.

## Why `UIHintElement` needs a new mode

`UIHintElement.setTarget` does `addChild(0, target)`: it moves the target inside the hint. That
is fine for a shop panel, but a graph node lives in `DraggableContainer`'s panned context, which
owns the node list, the links and the zoom. Re-parenting it would tear the graph apart.

The new mode instead leaves the target where it is and, while the hint is active, copies the
target's absolute box onto the hint every frame:

- hint `origin`/`align` = `Relative.TOP_LEFT`, so local `(0, 0)` is the highlighted box corner
  and the existing dim-overlay maths is valid;
- hint `size` = target absolute size divided by the hint parent's absolute scale;
- hint `pos` = `(targetAbsoluteTopLeft - parentAbsoluteTopLeft) / parentAbsoluteScale`;
- `maskContainer` resized to the same box plus the existing padding, as `childUpdate` does for
  adopted targets.

`targetAbsoluteTopLeft` is `target.getAbsolutePos2d() - target.getSize() * target.getOrigin() *
target.getAbsoluteScale()`. `getAbsolutePos2d()` is the target's *origin point*, so today the
dim hole is only correct for `TOP_LEFT`-origin targets; the shop's balance/info boxes are, a
graph node (origin `CENTER`) is not. The same helper replaces the raw `getAbsolutePos2d()` use
in `DarkOverlay` and `isTargetHovered`, which fixes that for every target and costs nothing for
the existing ones. Rotated nodes are followed by their unrotated box; the graph only rotates
nodes if a config asks for it, and a tutorial outline does not need to rotate.

Adopting mode (`new UIHintElement(key, target)` / `setTarget`) stays untouched for the shop and
loot-box menus.

## The sequence

Id: `quest-menu`. Hints, in order:

| Key | Target | Text key |
|---|---|---|
| `list` | `QuestListElement` | `i18n.simulator.quest.tutorial.list` |
| `take` | first node in state `AVAILABLE` | `i18n.simulator.quest.tutorial.take` |
| `details` | same node as `take` | `i18n.simulator.quest.tutorial.details` |

Suggested English copy (the real strings live in the language service):

- list: "Branches and their quests are listed here. Click a branch to open it."
- take: "This quest is available. Left-click it to take it."
- details: "Right-click a quest to see its requirements and rewards."

Text placement reuses `setTextOriginAndAlign`: to the right of the list panel
(`Relative.LEFT`, `Relative.RIGHT`), and above the node (`Relative.BOTTOM`, `Relative.TOP`).

### Target binding

`QuestMenu.bindQuestHints()` runs after `openBranch` has built the node elements and from
`setPayload` when it clears them:

- list hint: always `listElement`;
- take hint: the first node whose state is `AVAILABLE`, else the first node of the branch, else
  no target;
- details hint: the same node as the take hint, else the first node of the branch, else no target.

`AVAILABLE` is the client's `GraphNodeState` resolved by `QuestMenu.stateOf`, so the hint agrees
with the frame the node is drawn in and with what a left-click will claim. The server re-pushes
the payload after a claim, which rebuilds the branch and rebinds the hints; the take hint then
points at the next available quest, or at the branch's first node when none is left.

### When it plays

The menu calls `setInfoSequence(sequence)` and `addTutorialSequence(sequence)` in its
constructor, exactly as `ShopMenu` and `LootBoxMenu` do:

- `setInfoSequence` adds the "?" button and the tutorial modal, and makes
  `AbstractCanvasMenu.open()` restart the sequence when `TutorialService` has not recorded
  `quest-menu` as read;
- `TutorialSequence` records the id as read when the last hint is dismissed;
- `addTutorialSequence` makes the `quest-menu` handler able to `start(hintKey)` / `restart()` it.

Auto-play is gated on the open branch actually having an `AVAILABLE` node, so a menu opened on
an empty or fully locked graph does not burn the read flag on hints that cannot point at
anything. The gate overrides `tryOpenTutorial` in `QuestMenu` and returns false when no
available node exists; opening the "?" button later still replays the sequence, degrading to the
fallback targets above.

### Server-triggered play

`QuestMenuManager` gains a `getMenu()` accessor, and `SimulatorMod` registers:

```java
tutorialService.registerHintHandler("quest-menu",
        new MenuTutorialHintHandler(questMenuManager::getMenu));
```

Next to the existing `shop-menu` and `loot-box` registrations. A guide requirement can then send:

```yaml
hints:
  - type: element
    handlerId: quest-menu
    sequenceId: quest-menu
    hintKey: take        # optional; absent restarts the whole sequence
```

## i18n

New constants in `SimulatorI18n` under the existing `// Quest` block:

- `QUEST_TUTORIAL_LIST = "i18n.simulator.quest.tutorial.list"`
- `QUEST_TUTORIAL_TAKE = "i18n.simulator.quest.tutorial.take"`
- `QUEST_TUTORIAL_DETAILS = "i18n.simulator.quest.tutorial.details"`

Translations are added in the language service; the keys are the contract.

## Non-goals

- No server or payload change; hints are presentation only.
- No `simulators/configs` edit; the guide stage opts in separately.
- No new Wada tutorial topic; if one is added later, the same id shows the topic modal first.
- No changes to adopting-mode hints, so shop and loot-box look and behave exactly as before.
- Not teaching pinning, collapsing or HUD behaviour; the three requested steps only.

## Known limitations

- A hint advances on the first click outside its highlighted box (`TutorialObject.onMouseClick`),
  the same rule the shop uses, so clicking the highlighted element performs the action and a
  second click moves to the next hint.
- Rotated nodes are outlined by their unrotated box.
- If the branch has no nodes at all and the player replays via "?", hints `take` and `details`
  render nothing; the sequence still advances on clicks.

## Verification

- `./gradlew :mod:compileJava` (no mod test suite exists; the existing `commons`/`plugin`
  suites must stay green).
- Manual pass, first open of a fresh profile: hint 1 highlights the list; clicking a branch and
  then elsewhere advances; hint 2 sits on the first available node and follows pan and zoom;
  left-clicking it claims and the next payload rebinds; hint 3 explains right-click; finishing
  marks the tutorial read; reopening the menu does not auto-play; "?" replays.
- Manual pass on a branch with no available node: no auto-play.
- Guide-triggered pass: a config hint with `handlerId: quest-menu` starts the sequence.
