# Quest Menu Tutorial Hints Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a three-step, replayable tutorial walkthrough to the quest menu that highlights the quest list, the first available quest node, and explains right-click details.

**Architecture:** The quest menu owns a `TutorialSequence` of three `UIHintElement`s, like the shop and loot-box menus. Graph nodes cannot be re-parented into a hint, so `UIHintElement` gains an opt-in follow mode that tracks a target's absolute box each frame; the box maths lives in a pure `HintBox` helper with unit tests. The sequence auto-plays once on first open, rebinds after every server payload, and is reachable from a guide config through a new `quest-menu` hint handler.

**Tech Stack:** Java 8 (`mod`), Java 25 (`plugin`), EngineX 5.17.10 UI, JUnit 5, Gradle Kotlin DSL.

**Spec:** `docs/superpowers/specs/2026-10-27-quest-menu-tutorial-hints-design.md`

## Global Constraints

- `mod` stays Java 8; no Java 9+ syntax or APIs there.
- `commons` stays free of EngineX and Wada; it only carries the i18n key strings.
- Do not change adopting-mode hint behaviour; shop and loot-box must look and behave exactly as before.
- The sequence id is `quest-menu`; the hint keys are `list`, `take`, `details`.
- New i18n keys are `i18n.simulator.quest.tutorial.list`, `i18n.simulator.quest.tutorial.take`, `i18n.simulator.quest.tutorial.details`.
- Use Lombok `@Slf4j` if logging is needed; no new loggers.
- Commit after every task.

## Review Focus

- Opening the menu on a fresh profile with an available quest: the sequence plays once, and reopening never auto-plays again.
- Opening with no available node or an empty/locked branch: no auto-play, no exception, and a manual "?" replay still renders what it can.
- Panning and zooming while the "take" hint is active: the dim hole, outline and text stay on the node, not on its centre point.
- Claiming the highlighted quest and receiving the server's re-push: hints rebind to the next available node and never hold a removed element.
- Shop and loot-box hints after the `UIHintElement` change: adopted-target hints are pixel-identical and still advance the same way.

---

### Task 1: Hint box geometry helper

**Files:**
- Create: `mod/src/main/java/dev/matswuuu/simulator/tutorial/hint/HintBox.java`
- Create: `mod/src/test/java/dev/matswuuu/simulator/tutorial/hint/HintBoxTest.java`
- Modify: `mod/build.gradle.kts`

**Interfaces:**
- Consumes: `gg.cristalix.enginex.math.V3` and its `subtract`/`multiply`/`divide` overloads.
- Produces:
  - `static V3 HintBox.targetTopLeft(V3 originPoint, V3 size, V3 origin, V3 absoluteScale)`
  - `static V3 HintBox.hintPos(V3 targetTopLeft, V3 parentTopLeft, V3 parentScale)`
  - `static V3 HintBox.hintSize(V3 targetSize, V3 targetScale, V3 parentScale)`

- [ ] **Step 1: Add the mod test source set**

In `mod/build.gradle.kts`, add the JUnit dependencies and the test task after the existing `dependencies` block:

```kotlin
dependencies {
    api(project(":commons"))
    api(project(":mod-core"))

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
```

- [ ] **Step 2: Write the failing test**

Create `mod/src/test/java/dev/matswuuu/simulator/tutorial/hint/HintBoxTest.java`:

```java
package dev.matswuuu.simulator.tutorial.hint;

import gg.cristalix.enginex.math.V3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HintBoxTest {

    private static final double EPSILON = 1.0e-9;

    @Test
    void centredTarget_reportsItsTopLeftCorner() {
        V3 topLeft = HintBox.targetTopLeft(
                new V3(200, 150, 0),
                new V3(80, 80, 0),
                new V3(0.5, 0.5, 0),
                new V3(0.5, 0.5, 0));
        assertEquals(180, topLeft.getX(), EPSILON);
        assertEquals(130, topLeft.getY(), EPSILON);
    }

    @Test
    void topLeftTarget_isUnchanged() {
        V3 topLeft = HintBox.targetTopLeft(
                new V3(200, 150, 0),
                new V3(80, 80, 0),
                new V3(0, 0, 0),
                new V3(0.5, 0.5, 0));
        assertEquals(200, topLeft.getX(), EPSILON);
        assertEquals(150, topLeft.getY(), EPSILON);
    }

    @Test
    void hintInHalfScaledParent_mapsAbsoluteBoxIntoParentSpace() {
        V3 pos = HintBox.hintPos(
                new V3(180, 130, 0),
                new V3(0, 0, 0),
                new V3(0.5, 0.5, 0));
        assertEquals(360, pos.getX(), EPSILON);
        assertEquals(260, pos.getY(), EPSILON);
    }

    @Test
    void hintSize_keepsTheAbsoluteSize() {
        V3 size = HintBox.hintSize(
                new V3(80, 80, 0),
                new V3(0.5, 0.5, 0),
                new V3(0.5, 0.5, 0));
        assertEquals(80, size.getX(), EPSILON);
        assertEquals(80, size.getY(), EPSILON);
    }

    @Test
    void zoomedTarget_matchesItsOnScreenBox() {
        V3 size = HintBox.hintSize(
                new V3(64, 64, 0),
                new V3(1.25, 1.25, 0),
                new V3(0.5, 0.5, 0));
        assertEquals(160, size.getX(), EPSILON);
        assertEquals(160, size.getY(), EPSILON);

        V3 pos = HintBox.hintPos(
                new V3(40, 30, 0),
                new V3(10, 20, 0),
                new V3(0.5, 0.5, 0));
        assertEquals(60, pos.getX(), EPSILON);
        assertEquals(20, pos.getY(), EPSILON);
    }
}
```

- [ ] **Step 3: Run the test to verify it fails**

Run: `./gradlew :mod:test --tests dev.matswuuu.simulator.tutorial.hint.HintBoxTest`

Expected: compilation fails with `cannot find symbol: class HintBox`.

- [ ] **Step 4: Implement `HintBox`**

Create `mod/src/main/java/dev/matswuuu/simulator/tutorial/hint/HintBox.java`:

```java
package dev.matswuuu.simulator.tutorial.hint;

import gg.cristalix.enginex.math.V3;

/**
 * Pure geometry for a hint that follows a target it does not own.
 *
 * <p>Absolute sizes are the units the engine compares against the scaled resolution: element size
 * times absolute scale. A hint that lives outside the target's parent must undo that parent's
 * position and scale before writing its own local box, which is what these three methods do.
 */
final class HintBox {

    private HintBox() {
    }

    /**
     * The target's absolute top-left corner. {@code getAbsolutePos2d()} is the point the element's
     * origin lands on, not its corner, so a centred target needs half its scaled size backed out.
     */
    static V3 targetTopLeft(V3 originPoint, V3 size, V3 origin, V3 absoluteScale) {
        return originPoint.subtract(size.multiply(origin).multiply(absoluteScale));
    }

    /** The hint's local position for an absolute top-left, inside a parent at {@code parentTopLeft}. */
    static V3 hintPos(V3 targetTopLeft, V3 parentTopLeft, V3 parentScale) {
        return targetTopLeft.subtract(parentTopLeft).divide(parentScale);
    }

    /** The hint's local size that renders at the target's absolute size. */
    static V3 hintSize(V3 targetSize, V3 targetScale, V3 parentScale) {
        return targetSize.multiply(targetScale).divide(parentScale);
    }
}
```

- [ ] **Step 5: Run the test to verify it passes**

Run: `./gradlew :mod:test --tests dev.matswuuu.simulator.tutorial.hint.HintBoxTest`

Expected: `BUILD SUCCESSFUL`, 5 tests passed.

- [ ] **Step 6: Commit**

```bash
git add mod/build.gradle.kts mod/src/main/java/dev/matswuuu/simulator/tutorial/hint/HintBox.java mod/src/test/java/dev/matswuuu/simulator/tutorial/hint/HintBoxTest.java
git commit -m "feat(tutorial): add hint box geometry helper"
```

---

### Task 2: `UIHintElement` follow mode

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/tutorial/hint/UIHintElement.java`
- Test: none automated (EngineX element rendering needs the game runtime); verified by compile and the Task 6 manual pass.

**Interfaces:**
- Consumes: `HintBox.targetTopLeft`, `HintBox.hintPos`, `HintBox.hintSize` from Task 1; EngineX `AbstractElement#getLastParent`, `#getAbsolutePos2d`, `#getAbsoluteScale`, `#getOrigin`, `#getSize`, `#setOriginAndAlign`.
- Produces:
  - `public UIHintElement follow(AbstractElement<?> target)` — follows an element it must not re-parent; `null` clears the follow target.
  - Unchanged: `public UIHintElement setTarget(AbstractElement<?> target)` (adopting mode).

- [ ] **Step 1: Add the follow state**

In `UIHintElement`, next to `private AbstractElement<?> target;`, add:

```java
/** Whether {@link #target} is tracked in place instead of being adopted as a child. */
private boolean follow;
```

- [ ] **Step 2: Keep adopting mode from fighting follow mode**

In `setTarget`, before `this.target = target;`, drop the previous target and reset the mode:

```java
public UIHintElement setTarget(AbstractElement<?> target) {
    detachTarget();
    this.follow = false;
    ...
```

Add the shared detach. It deliberately does not touch `active`: `ShopMenu#rebuildLeftBlock` calls `setTarget` on a hint that may be mid-sequence, and the mode switch must leave the hint exactly as visible as it was.

```java
private void detachTarget() {
    if (darkOverlay != null) {
        if (!follow && this.target != null) {
            removeChild(this.target, darkOverlay);
        } else {
            removeChild(darkOverlay);
        }
        this.darkOverlay = null;
    } else if (!follow && this.target != null) {
        removeChild(this.target);
    }
    this.target = null;
    this.follow = false;
}

private void disableHint() {
    this.active = false;
    if (darkOverlay != null) {
        darkOverlay.setEnabled(false);
    }
    mask.setEnabled(false);
    textElement.setEnabled(false);
}
```

Guard the adopted-target branch of `childUpdate`:

```java
@Override
protected void childUpdate(AbstractElement<?> child) {
    super.childUpdate(child);
    if (!follow && child == target) {
        ...
    }
}
```

- [ ] **Step 3: Add `follow`**

```java
/**
 * Tracks {@code target} where it already lives instead of adopting it as a child. A graph node
 * cannot be re-parented into a hint: its container owns the node list, the links and the zoom.
 * The hint's box is refreshed every frame from the target's absolute box while the hint is active.
 * {@code null} clears the follow target.
 */
public UIHintElement follow(AbstractElement<?> target) {
    boolean wasActive = active;
    detachTarget();
    if (target == null) {
        disableHint();
        return this;
    }
    this.follow = true;
    this.target = target;
    this.darkOverlay = new DarkOverlay(this);
    darkOverlay.setRenderLayer(HINT_LAYER);
    addChild(darkOverlay);
    // Preserve the visibility a mid-sequence rebind found, so the hint that is on screen when the
    // server re-pushes a payload does not blink out until the next step.
    setActive(wasActive);
    return this;
}
```

- [ ] **Step 4: Refresh the followed box every frame**

Register in the constructor, after `start();`:

```java
registerEvent(PreRenderEvent.class, event -> syncFollow());
```

with the import `gg.cristalix.enginex.event.tick.PreRenderEvent`, and:

```java
private void syncFollow() {
    if (!follow || target == null || !active) {
        return;
    }
    AbstractElement<?> parent = getLastParent();
    if (parent == null) {
        return;
    }
    V3 parentScale = parent.getAbsoluteScale();
    if (parentScale.getX() == 0 || parentScale.getY() == 0) {
        return;
    }
    V3 topLeft = HintBox.targetTopLeft(
            target.getAbsolutePos2d(),
            target.getSize(),
            target.getOrigin(),
            target.getAbsoluteScale()
    );
    // TOP_LEFT keeps local (0, 0) on the highlighted corner, which is what DarkOverlay's maths
    // and the text anchors assume.
    setOriginAndAlign(Relative.TOP_LEFT);
    setSize(HintBox.hintSize(target.getSize(), target.getAbsoluteScale(), parentScale));
    setPos(HintBox.hintPos(topLeft, parent.getAbsolutePos2d(), parentScale));
    maskContainer.setSize(getSize().add(expandSize.add(new V3(14, 14))));
}
```

- [ ] **Step 5: Refresh before the opening animation**

At the top of `start()`, before `if (target == null) return;`, add:

```java
syncFollow();
```

Then replace the animated mask size target `target.getSize().add(new V3(2, 2))` with `getSize().add(new V3(2, 2))`. For an adopted target the two are identical, because `childUpdate` copies the target's size onto the hint; for a followed target only `getSize()` is the on-screen box, since the node's own size is in graph units.

- [ ] **Step 6: Make the target rect origin-aware**

Add a helper and use it in the two places that currently read `target.getAbsolutePos2d()` as a corner:

```java
private V3 targetTopLeft() {
    return HintBox.targetTopLeft(
            target.getAbsolutePos2d(),
            target.getSize(),
            target.getOrigin(),
            target.getAbsoluteScale()
    );
}
```

In `isTargetHovered()` replace `V3 targetPos = target.getAbsolutePos2d();` with `V3 targetPos = targetTopLeft();`.

In `DarkOverlay.render`, replace `V3 targetPos = target.getAbsolutePos2d();` with a call that runs against the overlay's stored target:

```java
V3 targetPos = HintBox.targetTopLeft(
        target.getAbsolutePos2d(),
        target.getSize(),
        target.getOrigin(),
        target.getAbsoluteScale());
```

Leave every other line of `DarkOverlay` untouched.

- [ ] **Step 7: Compile the module**

Run: `./gradlew :mod:compileJava`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 8: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/tutorial/hint/UIHintElement.java
git commit -m "feat(tutorial): let a hint follow a target it does not own"
```

---

### Task 3: Quest tutorial localization keys

**Files:**
- Modify: `commons/src/main/java/dev/matswuuu/simulator/i18n/SimulatorI18n.java` (the `// Quest` block, after `QUEST_REWARDS`)

**Interfaces:**
- Produces: `SimulatorI18n.QUEST_TUTORIAL_LIST`, `QUEST_TUTORIAL_TAKE`, `QUEST_TUTORIAL_DETAILS` (all `String` constants holding the payload keys).

- [ ] **Step 1: Add the constants**

```java
public static final String QUEST_TUTORIAL_LIST = "i18n.simulator.quest.tutorial.list";
public static final String QUEST_TUTORIAL_TAKE = "i18n.simulator.quest.tutorial.take";
public static final String QUEST_TUTORIAL_DETAILS = "i18n.simulator.quest.tutorial.details";
```

- [ ] **Step 2: Compile**

Run: `./gradlew :commons:compileJava`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Commit**

```bash
git add commons/src/main/java/dev/matswuuu/simulator/i18n/SimulatorI18n.java
git commit -m "feat(quest): add tutorial hint localization keys"
```

---

### Task 4: Quest menu sequence, binding and auto-play gate

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java`
- Modify: `mod/src/main/java/dev/matswuuu/simulator/element/menu/AbstractCanvasMenu.java` (auto-play hook)

**Interfaces:**
- Consumes: `UIHintElement.follow` (Task 2); the three i18n constants (Task 3); existing `TutorialSequence`, `AbstractCanvasMenu.setInfoSequence`, `AbstractCanvasMenu.addTutorialSequence`, `GraphNodeState`, `QuestListElement`, `GraphNodeElement`, `QuestMenu.findNode(String)`.
- Produces: `QuestMenu` owns sequence `quest-menu`; `AbstractCanvasMenu.canAutoPlayTutorial()` protected hook.

- [ ] **Step 1: Add the auto-play hook to `AbstractCanvasMenu`**

```java
/**
 * Whether an unread info sequence may start on its own when the menu opens. Menus that can be
 * opened with nothing to point at override this; the default keeps every other menu unchanged.
 */
protected boolean canAutoPlayTutorial() {
    return true;
}
```

and in `open()`:

```java
if (infoSequence != null && canAutoPlayTutorial() && tryOpenTutorial(infoSequence)) {
    infoSequence.restart();
}
```

- [ ] **Step 2: Declare the sequence and hints in `QuestMenu`**

Add the constant, fields and imports (`TutorialSequence`, `UIHintElement`, `SimulatorI18n`, `Relative`):

```java
private static final String TUTORIAL_ID = "quest-menu";

private final UIHintElement listHint;
private final UIHintElement takeHint;
private final UIHintElement detailsHint;
private final TutorialSequence tutorialSequence;
```

In the constructor, after `this.listElement = new QuestListElement();` and its three `setOn...` calls, before `this.helpElement = new QuestHelpElement();`:

```java
this.listHint = new UIHintElement("list")
        .setText(SimulatorI18n.of(SimulatorI18n.QUEST_TUTORIAL_LIST))
        .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
this.takeHint = new UIHintElement("take")
        .setText(SimulatorI18n.of(SimulatorI18n.QUEST_TUTORIAL_TAKE))
        .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
this.detailsHint = new UIHintElement("details")
        .setText(SimulatorI18n.of(SimulatorI18n.QUEST_TUTORIAL_DETAILS))
        .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);

this.tutorialSequence = new TutorialSequence(TUTORIAL_ID);
tutorialSequence.addHint(listHint, takeHint, detailsHint);
setInfoSequence(tutorialSequence);
addTutorialSequence(tutorialSequence);
```

In the `getRootElement().addChild(...)` call, append the three hints after `helpElement`:

```java
getRootElement()
        .addChild(background, nodeContainer, listElement, helpElement,
                listHint, takeHint, detailsHint);
```

- [ ] **Step 3: Add target binding**

```java
/**
 * Points the sequence at what the current branch can teach: the list panel, then the first quest
 * the player may take and, for the details step, that same quest. Falls back to the branch's first
 * node so a branch without an available quest still shows the node steps, and clears the node
 * hints when the branch has no nodes at all.
 */
private void bindQuestHints() {
    listHint.follow(listElement);

    GraphNodeElement target = firstNodeInState(GraphNodeState.AVAILABLE);
    if (target == null) {
        target = firstNode();
    }
    takeHint.follow(target);
    detailsHint.follow(target);
}

private GraphNodeElement firstNodeInState(GraphNodeState state) {
    for (AbstractElement<?> element : nodeContainer.getNodeElements()) {
        if (element instanceof GraphNodeElement && ((GraphNodeElement) element).getState() == state) {
            return (GraphNodeElement) element;
        }
    }
    return null;
}

private GraphNodeElement firstNode() {
    for (AbstractElement<?> element : nodeContainer.getNodeElements()) {
        if (element instanceof GraphNodeElement) {
            return (GraphNodeElement) element;
        }
    }
    return null;
}
```

- [ ] **Step 4: Bind at both graph lifecycles**

At the end of `openBranch`, after the open animation loop, add `bindQuestHints();`.

At the end of `setPayload`, after `listElement.setBranches(payload.getBranches(), payload.getBranchId());`, add `bindQuestHints();`.

Both calls are idempotent: a payload that opens a branch binds twice, and a payload that opens none leaves the node hints cleared and the list hint bound.

- [ ] **Step 5: Gate auto-play**

```java
@Override
protected boolean canAutoPlayTutorial() {
    // An empty or fully locked branch would burn the read flag on hints that cannot point at
    // anything, so the first run waits until there is a quest to take.
    return firstNodeInState(GraphNodeState.AVAILABLE) != null;
}
```

- [ ] **Step 6: Compile**

Run: `./gradlew :mod:compileJava`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenu.java mod/src/main/java/dev/matswuuu/simulator/element/menu/AbstractCanvasMenu.java
git commit -m "feat(quest): walk new players through the quest menu"
```

---

### Task 5: Server-triggered hints for the quest menu

**Files:**
- Modify: `mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java`
- Modify: `mod/src/main/java/dev/matswuuu/simulator/tutorial/handler/MenuTutorialHintHandler.java`
- Modify: `mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java`

**Interfaces:**
- Consumes: `QuestMenu` (Task 4) and the existing `TutorialSequence` lookup.
- Produces: `MenuTutorialHintHandler(Supplier<? extends TutorialObject>)` (widened from `Supplier<AbstractMenu>`); `QuestMenuManager.getMenu()`.

- [ ] **Step 1: Expose the quest menu**

In `QuestMenuManager`, add:

```java
public QuestMenu getMenu() {
    return questMenu;
}
```

- [ ] **Step 2: Let the handler accept any tutorial screen**

`QuestMenu` extends `AbstractCanvasMenu` directly, not `AbstractMenu`, so widen the handler's supplier. In `MenuTutorialHintHandler`:

```java
import dev.matswuuu.simulator.tutorial.TutorialObject;
...
private final Supplier<? extends TutorialObject> menuSupplier;

public MenuTutorialHintHandler(Supplier<? extends TutorialObject> menuSupplier) {
    this.menuSupplier = menuSupplier;
}
```

Replace the `AbstractMenu menu = menuSupplier.get();` lines in both methods with:

```java
TutorialObject menu = menuSupplier.get();
```

Remove the now-unused `import dev.matswuuu.simulator.element.menu.AbstractMenu;`. Both methods still call `getTutorialSequence(...)`, which is defined on `TutorialObject`. Existing `shop-menu` and `loot-box` registrations compile unchanged because `AbstractMenu` implements `TutorialObject`.

- [ ] **Step 3: Register the handler**

In `SimulatorMod`, replace `registerBean(new QuestMenuManager());` with

```java
QuestMenuManager questMenuManager = registerBean(new QuestMenuManager());
```

and add next to the other two hint handlers:

```java
tutorialService.registerHintHandler("quest-menu", new MenuTutorialHintHandler(questMenuManager::getMenu));
```

- [ ] **Step 4: Compile the whole mod**

Run: `./gradlew :mod:compileJava`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

```bash
git add mod/src/main/java/dev/matswuuu/simulator/quest/QuestMenuManager.java mod/src/main/java/dev/matswuuu/simulator/tutorial/handler/MenuTutorialHintHandler.java mod/src/main/java/dev/matswuuu/simulator/SimulatorMod.java
git commit -m "feat(quest): let guide stages trigger the quest menu tutorial"
```

---

### Task 6: Full verification

**Files:** none; verification only. Record results in the commit message or PR description.

**Interfaces:**
- Consumes: everything above.
- Produces: a verified branch.

- [ ] **Step 1: Run the module test suites**

Run: `./gradlew :commons:test :mod:test`

Expected: `BUILD SUCCESSFUL`; `HintBoxTest` passes and the existing `commons` suites stay green.

- [ ] **Step 2: Compile every touched module**

Run: `./gradlew :commons:compileJava :mod:compileJava`

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Manual pass, fresh profile with an available quest**

Open the quest menu and confirm, in order:

1. Hint `list` dims the screen and outlines the left panel; clicking a branch and then outside advances.
2. Hint `take` outlines the first available node, including after panning and zooming.
3. Left-clicking that node claims the quest; the next payload moves the outline to the next available node.
4. Hint `details` explains right-click; right-clicking opens the info modal with requirements and rewards.
5. Finishing marks the tutorial read; closing and reopening the menu does not auto-play; the "?" button replays from step 1.

- [ ] **Step 4: Manual pass, degraded cases**

Open a branch with no available quest (all locked or all taken) and an empty branch:

- no auto-play on first open;
- no exception;
- "?" replay highlights what exists and advances on clicks.

- [ ] **Step 5: Regression pass on the other tutorials**

Open the shop and a loot box on a fresh profile: the existing hints still outline their targets, still advance on outside clicks, and still replay from "?".

- [ ] **Step 6: Guide-triggered pass**

With a config hint `handlerId: quest-menu`, `sequenceId: quest-menu`, `hintKey: take`, entering the requirement starts the sequence at the `take` step.

- [ ] **Step 7: Commit any fixes**

```bash
git add -A
git commit -m "fix(quest): address tutorial verification findings"
```
