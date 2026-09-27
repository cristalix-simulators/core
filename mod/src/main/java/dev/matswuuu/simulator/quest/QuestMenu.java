package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.graph.GraphBackgroundElement;
import dev.matswuuu.simulator.element.graph.GraphBackgroundMode;
import dev.matswuuu.simulator.element.graph.GraphLinkColors;
import dev.matswuuu.simulator.element.graph.GraphLinkRenderer;
import dev.matswuuu.simulator.element.graph.GraphNodeElement;
import dev.matswuuu.simulator.element.graph.GraphNodeFrames;
import dev.matswuuu.simulator.element.graph.GraphNodeState;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.menu.GraphNodeSettings;
import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.xdark.clientapi.render.ScaledResolution;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.AnimationClip;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.element.GuiScreenCloseEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.util.TimeUtil;
import lombok.Setter;

import java.util.*;
import java.util.function.Function;

public class QuestMenu extends AbstractMenu {

    private static final V3 QUEST_SIZE = new V3(32, 32);
    private static final double TICK_STEP = 0.05;
    private static final double NODE_OPEN_DURATION = 0.13;
    private static final double NODE_OPEN_STAGGER = 0.02;
    private static final double NODE_CLOSE_DURATION = 0.1;
    private static final double LINK_OPEN_DURATION = 0.13;
    private static final double LINK_CLOSE_DURATION = 0.1;
    private static final double DEFAULT_SELECTED_NODE_SCALE = 1.1;
    /** Clip id behind {@link SimpleAnimation#playScale}, stopped before a direct scale write. */
    private static final String NODE_SCALE_CLIP = "simple_scale";
    private static final double FOCUS_SCALE = 1.0;

    private final Container root = new Container();
    private final DraggableContainer<Object> nodeContainer;
    private final GraphBackgroundElement background = new GraphBackgroundElement();
    private final QuestListElement listElement;
    private final GraphLinkRenderer linkRenderer = new GraphLinkRenderer();
    private final Map<AbstractElement<?>, LinkAnim> linkAnimations = new IdentityHashMap<>();
    private GraphLinkColors linkColors;
    private Map<String, GraphNodeState> nodeStates = Collections.emptyMap();
    private double selectedNodeScale = DEFAULT_SELECTED_NODE_SCALE;
    private double openElapsed;
    private int branchGeneration;
    private long lastTick;
    private boolean linksClosing;

    @Setter
    private Function<QuestData, AbstractElement<?>> questElementFactory = this::createQuestElement;

    public QuestMenu() {
        this.nodeContainer = new DraggableContainer<>();
        nodeContainer.setNodeFactory(data -> questElementFactory.apply((QuestData) data));
        nodeContainer.setLineRenderer(this::renderLink);
        nodeContainer.registerEvent(PreRenderEvent.class, event -> tickLinks());

        this.listElement = new QuestListElement();
        listElement.setCarveSize(0);
        listElement.setOnQuestSelected(this::highlightQuest);
        listElement.setOnQuestDeselected(this::unhighlightQuest);
        listElement.setOnBranchOpened(this::showBranch);

        background.registerEvent(PreRenderEvent.class, event -> {
            V3 contextPos = nodeContainer.getContextPos();
            if (contextPos != null) {
                background.setTreeOffset(new V3(contextPos.getX(), contextPos.getY()));
            }
            V3 contextScale = nodeContainer.getContextScale();
            if (contextScale != null) {
                background.setZoom(contextScale.getX());
            }
            refreshHalos();
            background.tick(TICK_STEP);
        });

        root.addChild(background, nodeContainer, listElement);

        getRootElement()
                .addChild(root);
    }

    @Override
    public AbstractGuiScreen setSize(V3 size) {
        ScaledResolution resolution = Enginex.getClientApi().resolution();
        V3 design = new V3(
                even(resolution.getScaledWidth_double() * resolution.getScaleFactor()),
                even(resolution.getScaledHeight_double() * resolution.getScaleFactor())
        );
        root.setSize(design);

        // The scene is drawn full-bleed: updateResize fits the root into the screen box
        // with a margin on every side, so the design box alone leaves that margin showing.
        // Wada's talent menu covered it with a negative inset scaled by the menu scale; a
        // layout inset cannot grow a fixed box here, so the viewport box is centred on
        // the design box instead. The root keeps the design size on purpose — it is what
        // updateResize fits against, so feeding the viewport back into it would shrink
        // scaleGui on every resize.
        V3 viewport = new V3(
                even(size.getX() / getScaleGui()),
                even(size.getY() / getScaleGui())
        );
        V3 offset = new V3(
                even(-(viewport.getX() - design.getX()) / 2),
                even(-(viewport.getY() - design.getY()) / 2),
                0
        );

        background.setPos(offset).setSize(viewport);
        nodeContainer.setPos(offset).setSize(viewport);
        listElement.setPos(offset)
                .setSize(new V3(QuestListElement.PANEL_WIDTH, viewport.getY()));
        return super.setSize(size);
    }

    /**
     * Snaps a length to the nearest even value. The viewport and the offset are both
     * halved to centre one box on the other, so an odd input leaves a half unit behind
     * and every child inside is laid out on a fractional pixel.
     */
    private static double even(double value) {
        return Math.round(value / 2.0) * 2.0;
    }

    @Override
    protected void animationOpen() {
        openElapsed = 0;
        linksClosing = false;
        lastTick = 0;
        List<AbstractElement<?>> nodes = nodeContainer.getNodeElements();
        for (int i = 0; i < nodes.size(); i++) {
            double delay = i * NODE_OPEN_STAGGER;
            animateNodeOpen(nodes.get(i), delay);
            linkAnimations.put(nodes.get(i), new LinkAnim(delay));
        }
    }

    @Override
    protected void animationClose() {
        linksClosing = true;
        lastTick = 0;
        for (AbstractElement<?> node : nodeContainer.getNodeElements()) {
            animateNodeClose(node);
        }
        Animation.play(root, "wait", NODE_CLOSE_DURATION, (e, p) -> {}).onComplete(e -> {
            fireEvent(new GuiScreenCloseEvent(this));
            Enginex.getMinecraft().displayScreen(null);
            Enginex.setCurrentScreen(null);
        });
    }

    private void tickLinks() {
        linkRenderer.tick(TICK_STEP);
        long now = TimeUtil.monotonicMillis();
        double delta = lastTick == 0 ? 0 : (now - lastTick) / 1000.0;
        lastTick = now;
        if (linksClosing) {
            double step = delta / LINK_CLOSE_DURATION;
            for (LinkAnim anim : linkAnimations.values()) {
                anim.progress = Math.max(0, anim.progress - step);
            }
            return;
        }
        openElapsed += delta;
        for (LinkAnim anim : linkAnimations.values()) {
            double progress = MathUtil.clamp((openElapsed - anim.delay) / LINK_OPEN_DURATION, 0, 1);
            anim.progress = EasingFunc.EASE_OUT_CIRC.apply(progress);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static AnimationClip<?> animateNodeOpen(AbstractElement<?> node, double delay) {
        node.setScale(new V3(0, 0));
        return SimpleAnimation.playScale(
                (AbstractElement) node,
                new V3(1, 1),
                NODE_OPEN_DURATION,
                delay,
                EasingFunc.EASE_OUT_CIRC
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static AnimationClip<?> animateNodeClose(AbstractElement<?> node) {
        return SimpleAnimation.playScale(
                (AbstractElement) node,
                new V3(0, 0),
                NODE_CLOSE_DURATION,
                EasingFunc.EASE_OUT_CIRC
        );
    }

    public void setPayload(QuestMenuPayload payload) {
        this.nodeStates = new HashMap<>();
        nodeContainer.setNodes(Collections.emptyList());
        linkAnimations.clear();
        listElement.setBranches(payload.getBranches());
        listElement.setStyle(payload.getSettings().getList());
        applySettings(payload.getSettings());
    }

    /**
     * Swaps the graph for the branch the list just opened. The nodes of the previous
     * branch shrink out first and the new ones pop in, so only one branch is ever on
     * screen. A branch picked mid-flight bumps the generation and drops the pending
     * swap, which would otherwise rebuild the graph behind the newer request.
     */
    private void showBranch(QuestBranch branch) {
        int generation = ++branchGeneration;
        List<AbstractElement<?>> closing = nodeContainer.getNodeElements();
        if (closing.isEmpty()) {
            openBranch(branch);
            return;
        }
        AnimationClip<?> last = null;
        for (AbstractElement<?> node : closing) {
            last = animateNodeClose(node);
        }
        if (last != null) {
            last.onComplete(element -> {
                if (generation == branchGeneration) {
                    openBranch(branch);
                }
            });
        }
    }

    /**
     * Builds the graph for a branch and plays the open animation on it. Only the open
     * branch is ever loaded, so opening another one replaces the nodes instead of adding.
     */
    private void openBranch(QuestBranch branch) {
        nodeStates = resolveStates(branch.getQuests());
        List<Node<Object>> nodes = new ArrayList<>();
        for (QuestData quest : branch.getQuests().values()) {
            GraphNodeSettings nodeSettings = quest.getNodeSettings();

            Node<Object> node = new Node<>();
            node.setId(quest.getId());
            node.setData(quest);
            node.setPos(MessageUtils.from(nodeSettings.getPos()));
            node.setRotation(MessageUtils.from(nodeSettings.getRotation()));
            node.setSize(QUEST_SIZE);
            node.setParents(quest.getParents());
            nodes.add(node);
        }
        nodeContainer.setNodes(nodes);

        openElapsed = 0;
        linksClosing = false;
        lastTick = 0;
        linkAnimations.clear();
        List<AbstractElement<?>> opened = nodeContainer.getNodeElements();
        for (int i = 0; i < opened.size(); i++) {
            double delay = i * NODE_OPEN_STAGGER;
            animateNodeOpen(opened.get(i), delay);
            linkAnimations.put(opened.get(i), new LinkAnim(delay));
        }
    }

    private void highlightQuest(QuestData quest) {
        findNode(quest).ifPresent(node -> {
            // The selection owns the scale from here on, so an in-flight open
            // animation must not keep writing over it.
            Animation.stop(node, NODE_SCALE_CLIP);
            node.setScale(new V3(selectedNodeScale, selectedNodeScale));
            nodeContainer.focusOn(node, FOCUS_SCALE);
        });
    }

    private void unhighlightQuest(QuestData quest) {
        findNode(quest).ifPresent(node -> {
            Animation.stop(node, NODE_SCALE_CLIP);
            node.setScale(new V3(1, 1));
        });
    }

    private Optional<AbstractElement<?>> findNode(QuestData quest) {
        return nodeContainer.getNodeElements().stream()
                .filter(node -> node.getId().equals(quest.getId()))
                .findFirst();
    }

    /**
     * Feeds the background halo layer with the taken nodes. Halos are graph-space
     * centers, so the background applies the same pan and zoom the container does.
     */
    private void refreshHalos() {
        List<GraphBackgroundElement.NodeHalo> halos = new ArrayList<>();
        for (AbstractElement<?> node : nodeContainer.getNodeElements()) {
            if (!isTaken(nodeState(node))) {
                continue;
            }
            V3 center = nodeContainer.getNodeCenter(node);
            halos.add(new GraphBackgroundElement.NodeHalo(
                    center.getX(),
                    center.getY(),
                    node.getSize().getX()
            ));
        }
        background.setHalos(halos);
    }

    private void applySettings(MenuBackgroundSettings settings) {
        background.setBackgroundTexture(settings.getBackgroundTexture());
        background.setBackgroundMode(GraphBackgroundMode.valueOf(settings.getBackgroundMode()));
        background.setBackgroundParallax(settings.getBackgroundParallax());
        background.setBackgroundSourceSize(settings.getBackgroundWidth(), settings.getBackgroundHeight());
        background.setDecorTextures(settings.getDecorDisplays());
        background.setDecorCount(settings.getDecorCount());
        background.setDecorFrames(settings.getDecorFrames());
        background.setDottedBackground(settings.isDottedBackground());
        MenuBackgroundSettings.QuestList list = settings.getList();
        if (list != null && list.getSelectedScale() > 0) {
            selectedNodeScale = list.getSelectedScale();
        }
        if (settings.getMaxScale() > settings.getMinScale() && settings.getMinScale() > 0) {
            nodeContainer.setMinScale(settings.getMinScale());
            nodeContainer.setMaxScale(settings.getMaxScale());
        }
        MenuBackgroundSettings.LinkColors colors = settings.getLinkColors();
        if (colors == null) {
            linkColors = null;
        } else {
            linkColors = new GraphLinkColors()
                    .setLockedFill(new Color(colors.getLockedFill()))
                    .setLockedStroke(new Color(colors.getLockedStroke()))
                    .setAvailableFill(new Color(colors.getAvailableFill()))
                    .setAvailableStroke(new Color(colors.getAvailableStroke()))
                    .setUnlockedFill(new Color(colors.getUnlockedFill()))
                    .setUnlockedStroke(new Color(colors.getUnlockedStroke()))
                    .setExcludedFill(new Color(colors.getExcludedFill()))
                    .setExcludedStroke(new Color(colors.getExcludedStroke()));
        }
    }

    private AbstractElement<?> createQuestElement(QuestData quest) {
        GraphNodeElement element = new GraphNodeElement()
                .setState(nodeStates.get(quest.getId()));
        GraphNodeSettings nodeSettings = quest.getNodeSettings();
        GraphNodeFrames frames = new GraphNodeFrames()
                .setLocked(nodeSettings.getLocked())
                .setExcluded(nodeSettings.getExcluded())
                .setAvailable(nodeSettings.getAvailable())
                .setAffordable(nodeSettings.getAffordable())
                .setUnlocked(nodeSettings.getUnlocked());
        if (!frames.isEmpty()) {
            element.setFrames(frames);
        }
        element.setDisplay(nodeSettings.getTexture());
        element.registerEvent(PreRenderEvent.class, event -> element.tick(TICK_STEP));

        Tooltip.add(element, () -> Tooltip.update(
                quest.getId(),
                Collections.emptyList(),
                null
        ));
        return element;
    }

    private static final Color LINK_GOLD = new Color(239 / 255.0, 172 / 255.0, 0.0, 1.0);
    private static final Color LINK_GREY = new Color(112 / 255.0, 112 / 255.0, 112 / 255.0, 1.0);
    private static final Color LINK_RED = new Color(74 / 255.0, 15 / 255.0, 21 / 255.0, 1.0);
    private static final Color LINK_DARK = new Color(54 / 255.0, 54 / 255.0, 54 / 255.0, 1.0);

    private void renderLink(AbstractElement<?> parent, AbstractElement<?> child) {
        V3 start = nodeContainer.getNodeCenter(parent);
        V3 end = nodeContainer.getNodeCenter(child);
        double progress = linkProgress(child);
        double tipX = start.getX() + (end.getX() - start.getX()) * progress;
        double tipY = start.getY() + (end.getY() - start.getY()) * progress;
        GraphLinkRenderer.Link link = new GraphLinkRenderer.Link(start.getX(), start.getY(), tipX, tipY);
        Color defaultFill = new Color(0.5, 0.5, 0.5, 0.62);
        Color defaultStroke = new Color(0.1, 0.1, 0.1, 0.62);
        if (linkColors == null) {
            styleLink(link, nodeState(parent), nodeState(child));
        } else {
            GraphNodeState state = nodeState(child);
            link.fill = linkColors.fillFor(state, defaultFill);
            link.stroke = linkColors.strokeFor(state, defaultStroke);
        }
        linkRenderer.renderLinks(Collections.singletonList(link), getAbsoluteAlpha(), 0.0);
    }

    static void styleLink(GraphLinkRenderer.Link link, GraphNodeState parentState, GraphNodeState childState) {
        if (parentState == GraphNodeState.EXCLUDED || childState == GraphNodeState.EXCLUDED) {
            link.fill = LINK_RED;
        } else if (isTaken(parentState) && isTaken(childState)) {
            link.fill = LINK_GREY;
        } else if (!isTaken(childState) || isTaken(parentState)) {
            link.fill = LINK_GOLD;
        } else {
            link.fill = LINK_DARK;
        }
        link.stroke = null;
        link.animated = isTaken(childState) && !isTaken(parentState);
    }

    private static GraphNodeState nodeState(AbstractElement<?> element) {
        if (element instanceof GraphNodeElement) {
            return ((GraphNodeElement) element).getState();
        }
        return null;
    }

    private static boolean isTaken(GraphNodeState state) {
        return state != null && state.isTaken();
    }

    static Map<String, GraphNodeState> resolveStates(Map<String, QuestData> quests) {
        Map<String, GraphNodeState> states = new HashMap<>();
        for (Map.Entry<String, QuestData> entry : quests.entrySet()) {
            states.put(entry.getKey(), stateOf(entry.getValue(), quests));
        }
        return states;
    }

    private static GraphNodeState stateOf(QuestData quest,
                                          Map<String, QuestData> quests) {
        if (quest.isCompleted()) {
            return GraphNodeState.MAXED;
        }
        List<String> parents = quest.getParents();
        boolean parentsDone = parents.stream()
                .map(quests::get)
                .allMatch(parent -> parent != null && parent.isCompleted());
        return parentsDone ? GraphNodeState.AVAILABLE : GraphNodeState.LOCKED;
    }

    private double linkProgress(AbstractElement<?> child) {
        LinkAnim anim = linkAnimations.get(child);
        return anim == null ? 1.0 : anim.progress;
    }

    /**
     * Per-child link draw state. Every link ending at the same node shares it, so
     * multi-parent nodes keep a single timeline.
     */
    private static final class LinkAnim {

        private final double delay;
        private double progress;

        private LinkAnim(double delay) {
            this.delay = delay;
        }

    }

}
