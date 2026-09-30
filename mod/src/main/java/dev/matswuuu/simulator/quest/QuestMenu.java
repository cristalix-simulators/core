package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.graph.GraphBackgroundElement;
import dev.matswuuu.simulator.element.graph.GraphBackgroundMode;
import dev.matswuuu.simulator.element.graph.GraphLink;
import dev.matswuuu.simulator.element.graph.GraphLinkColors;
import dev.matswuuu.simulator.element.graph.GraphLinkRenderer;
import dev.matswuuu.simulator.element.graph.GraphNodeElement;
import dev.matswuuu.simulator.element.graph.GraphNodeFrames;
import dev.matswuuu.simulator.element.graph.GraphNodeState;
import dev.matswuuu.simulator.element.graph.GraphStyle;
import dev.matswuuu.simulator.element.menu.AbstractCanvasMenu;
import dev.matswuuu.simulator.element.menu.MenuManager;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.menu.GraphNodeSettings;
import dev.matswuuu.simulator.menu.MenuBackgroundSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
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
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.event.input.MouseLeftReleaseEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.util.TimeUtil;
import lombok.Setter;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

public class QuestMenu extends AbstractCanvasMenu<Container> {

    private static final double NODE_OPEN_DURATION = 0.13;
    private static final double NODE_OPEN_STAGGER = 0.02;
    private static final double NODE_CLOSE_DURATION = 0.1;
    private static final double LINK_OPEN_DURATION = 0.13;
    private static final double LINK_CLOSE_DURATION = 0.1;
    private static final double DEFAULT_SELECTED_NODE_SCALE = 1.1;
    /** Clip id behind {@link SimpleAnimation#playScale}, stopped before a direct scale write. */
    private static final String NODE_SCALE_CLIP = "simple_scale";
    private static final double FOCUS_SCALE = 1.0;

    private final DraggableContainer<Object> nodeContainer;
    private final GraphBackgroundElement background = new GraphBackgroundElement();
    private final QuestListElement listElement;
    private final GraphLinkRenderer linkRenderer = new GraphLinkRenderer();
    private final Map<AbstractElement<?>, LinkAnim> linkAnimations = new IdentityHashMap<>();
    /** The connections of the open branch, built once when it opens and animated every frame. */
    private final List<GraphLink> links = new ArrayList<>();
    /** Reused so the per-frame draw of the links does not allocate. */
    private final List<GraphLink> visibleLinks = new ArrayList<>();
    private GraphStyle style = new GraphStyle();
    private Map<String, GraphNodeState> nodeStates = Collections.emptyMap();
    private double selectedNodeScale = DEFAULT_SELECTED_NODE_SCALE;
    private double openElapsed;
    private int branchGeneration;
    private long lastTick;
    private boolean linksClosing;

    @Setter
    private Function<QuestData, AbstractElement<?>> questElementFactory = this::createQuestElement;

    public QuestMenu() {
        // A plain container root, not a layout: every child below is placed by hand, in
        // design pixels, against the box setSize() computes. The engine centres it.
        super(new Container());

        // The scene is drawn full-bleed, so it wants no fit margin. The engine fits the
        // root against its own box *plus* spacing on every side, so a design box equal to
        // the resolution always overflows that fit box and the engine answers with a
        // fitted-down fractional scale instead of its clean base 0.5 — and that fraction is
        // the scale every glyph and sprite is rasterised at, so a linear-filtered resample
        // of the font atlas and the text comes out soft. With no margin the fit is an
        // identity, scaleGui stays 0.5, and that is the same value every other enginex menu
        // gets, which is why their text is crisp.
        setSpacingX(0);
        setSpacingY(0);

        this.nodeContainer = new DraggableContainer<>();
        nodeContainer.setNodeFactory(data -> questElementFactory.apply((QuestData) data));
        // The node cull has to land in the same frame as the link draw, and the link draw
        // happens one level deeper: this mask's preRender runs before its children are
        // transformed, so the pass registered below is still ahead of it. That ordering
        // is the whole point of the split — the engine does it for us, in the one order
        // that is right, with nothing to keep in sync by hand.
        nodeContainer.registerEvent(PreRenderEvent.class, event -> {
            tickLinks();
            cullNodes();
        });
        // A link is drawn between the raw getPos() of its two nodes, so it has to be
        // emitted from inside the panned context: that is the only transform that carries
        // both the camera and the mask stencil. Drawn from this element's own preRender
        // the vertices would be in screen space and would jump to the mirrored position
        // as soon as focusOn moves the camera, while the nodes stayed put.
        nodeContainer.setLinkPass(this::renderLinks);

        this.listElement = new QuestListElement();
        listElement.setCarveSize(0);
        listElement.setOnQuestSelected(this::highlightQuest);
        listElement.setOnQuestDeselected(this::unhighlightQuest);
        listElement.setOnBranchOpened(this::showBranch);

        background.registerEvent(PreRenderEvent.class, event -> {
            V3 contextScale = nodeContainer.getContextScale();
            // The background box is the viewport, so it only needs the camera the container
            // hands down; its own element transform takes care of the rest.
            background.setCamera(
                    nodeContainer.getContextPos(),
                    contextScale == null ? 1.0 : contextScale.getX()
            );
            background.tick(Enginex.getPartialTicks());
        });

        getRootElement()
                .addChild(background, nodeContainer, listElement);
    }

    @Override
    public void updateResize(AbstractElement<?> element, boolean modal) {
        // The engine reads the root size at the top of updateResize and only calls setSize at
        // the bottom, so it would fit the design box of the *previous* resolution. That fit is
        // what scaleGui comes out of, and a stale box makes it fractional with nothing left to
        // recompute it. Writing the box first makes the fit see the resolution it is fitting.
        if (!modal && element == getRootElement()) {
            getRootElement().setSize(designSize());
        }
        super.updateResize(element, modal);
    }

    @Override
    public AbstractGuiScreen setSize(V3 size) {
        // The design box is the screen, one to one, so every child sits flush at the root's
        // top-left corner with no margin to swallow and no offset to compensate. The lever
        // that bought that is the zero spacing in the constructor, not anything decided here:
        // the engine derives scaleGui from the root box and the spacing alone, and it never
        // reads a word of this method. The viewport and offset that used to live here were
        // the old margin being paid back — dividing the engine's box by the fitted-down
        // scaleGui and centring the result — and with the margin gone they were the design
        // box wearing a disguise.
        //
        // The size argument is ignored on purpose: it is the box the engine fitted the root
        // into, which is half the design box and therefore only right by accident. Deriving
        // the box from the resolution instead is what keeps this correct on the one path
        // that reaches it, the updateResize above.
        V3 design = designSize();
        // The root keeps the design box on purpose: it is what updateResize fits against, so
        // handing it the viewport would shrink scaleGui on every resize. Nothing else may
        // resize the root either. (That is a different rule from the one in
        // DraggableContainer, which is about its unsized panned context, not this root.)
        getRootElement().setSize(design);

        background.setSize(design);
        nodeContainer.setSize(design);
        listElement.setSize(new V3(QuestListElement.PANEL_WIDTH, design.getY()));
        return super.setSize(size);
    }

    @Override
    public void open() {
        // The quest menu is a root screen: no header, so no back button and no chain to go
        // back through. It also never joins the menu stack itself, being an
        // AbstractCanvasMenu rather than an AbstractMenu. That combination used to leak:
        // opening it over another menu kept that menu's entry, and closing the quest menu
        // popped nothing because the quest menu was not on the stack to be popped. The
        // stack was then left describing a chain that no longer existed, and the next menu
        // to open came up with a back button pointing at a menu the player had left.
        MenuManager.get().clearMenuStack();

        super.open();
        // AbstractCanvasMenu has no header to hang an open animation off, so the staggered
        // node and link reveal is started here.
        animationOpen();
    }

    /**
     * The design box: the display resolution, unsnapped. A design unit is one unit of the
     * root's own space, which is the screen's space, and this box is exactly twice the box
     * {@code updateResize} fits the root against — that two to one is the whole invariant,
     * because a root running at the engine's 0.5 turns it back into the screen at 1:1.
     * Anything else, a rounding of this box included, overflows the fit box and brings back
     * the fitted-down fractional scale.
     *
     * <p>That is the same relationship a normal menu's root-local units have to the screen,
     * and preserving it is the point: {@code Text} renders its glyphs at twice its own local
     * size, so a font pixel spans two design units and is rasterised exactly as it is in
     * every other menu. An odd display dimension does cost a half logical pixel at one
     * screen edge, because the engine rounds both the centring translate and the {@code
     * Relative.CENTER} origin offset with {@code Math.round}; that is the engine's own
     * rounding of an odd box, it moves the whole scene together rather than resampling
     * anything, and snapping the box to dodge it only trades it for a fractional scale.
     */
    private static V3 designSize() {
        ScaledResolution resolution = Enginex.getClientApi().resolution();
        return new V3(
                resolution.getScaledWidth_double() * resolution.getScaleFactor(),
                resolution.getScaledHeight_double() * resolution.getScaleFactor()
        );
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
        Animation.play(getRootElement(), "wait", NODE_CLOSE_DURATION, (e, p) -> {}).onComplete(e -> {
            fireEvent(new GuiScreenCloseEvent(this));
            Enginex.getMinecraft().displayScreen(null);
            Enginex.setCurrentScreen(null);
        });
    }

    private void tickLinks() {
        linkRenderer.advance(Enginex.getPartialTicks());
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
        // The previous payload's branch swap may still be waiting on its close animation,
        // and the graph it would rebuild no longer exists. Dropping it here also covers the
        // empty branch list, where setBranches opens nothing and cannot bump the count.
        branchGeneration++;
        nodeContainer.setNodes(Collections.emptyList());
        // The graph is empty now, so neither the links nor the halos of the previous
        // payload may survive into it.
        background.setNodes(graphNodes());
        links.clear();
        linkAnimations.clear();
        MenuBackgroundSettings settings = payload.getSettings();
        listElement.setStyle(settings.getList());
        applySettings(settings);
        // Last, because opening the branch builds the graph against the style above.
        listElement.setBranches(payload.getBranches(), payload.getBranchId());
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
            node.setSize(MessageUtils.from(nodeSettings.getSize()));
            node.setParents(quest.getParents());
            nodes.add(node);
        }
        nodeContainer.setNodes(nodes);
        // The background draws the halo behind every taken node and the stencil mask around
        // every node, so it needs the branch it is showing.
        background.setNodes(graphNodes());
        buildLinks();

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

    private void applySettings(MenuBackgroundSettings settings) {
        style = new GraphStyle()
                .setBackgroundTexture(settings.getBackgroundTexture())
                .setBackgroundParallax(settings.getBackgroundParallax())
                .setBackgroundMode(resolveBackgroundMode(settings.getBackgroundMode()))
                .setBackgroundWidth(settings.getBackgroundWidth())
                .setBackgroundHeight(settings.getBackgroundHeight())
                .setDecorTextures(resolveDecorTextures(settings.getDecorDisplays()))
                .setDecorCount(settings.getDecorCount())
                .setDecorFrames(settings.getDecorFrames())
                .setDottedBackground(settings.isDottedBackground())
                .setLinkColors(resolveLinkColors(settings.getLinkColors()));
        // A new style rebuilds the renderers against the new colours. The links are not
        // refreshed here: buildLinks runs after this and colours each link as it builds it.
        background.setStyle(style);

        MenuBackgroundSettings.QuestList list = settings.getList();
        if (list != null && list.getSelectedScale() > 0) {
            selectedNodeScale = list.getSelectedScale();
        }
        if (settings.getMaxScale() > settings.getMinScale() && settings.getMinScale() > 0) {
            nodeContainer.setMinScale(settings.getMinScale());
            nodeContainer.setMaxScale(settings.getMaxScale());
        }
    }

    /**
     * The mode travels as a raw config string, so a missing or misspelt one must not take
     * the whole menu down with it: anything unresolvable falls back to {@code FILL}, the
     * same default the style itself carries.
     */
    private static GraphBackgroundMode resolveBackgroundMode(String mode) {
        if (mode == null || mode.trim().isEmpty()) {
            return GraphBackgroundMode.FILL;
        }
        try {
            return GraphBackgroundMode.valueOf(mode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return GraphBackgroundMode.FILL;
        }
    }

    /** The style wants texture paths, the payload carries display objects: only the textures survive. */
    private static List<String> resolveDecorTextures(List<Display> decorDisplays) {
        List<String> textures = new ArrayList<>();
        if (decorDisplays == null) {
            return textures;
        }
        for (Display display : decorDisplays) {
            if (display instanceof TextureDisplay && ((TextureDisplay) display).isValid()) {
                textures.add(((TextureDisplay) display).getPath());
            }
        }
        return textures;
    }

    /**
     * Every colour is optional in the config, and a setter with a null argument would throw
     * the default away, so only the entries the config actually carries are written.
     */
    private static GraphLinkColors resolveLinkColors(MenuBackgroundSettings.LinkColors colors) {
        GraphLinkColors resolved = new GraphLinkColors();
        if (colors == null) {
            return resolved;
        }
        color(resolved::setLockedFill, colors.getLockedFill());
        color(resolved::setLockedStroke, colors.getLockedStroke());
        color(resolved::setAvailableFill, colors.getAvailableFill());
        color(resolved::setAvailableStroke, colors.getAvailableStroke());
        color(resolved::setUnlockedFill, colors.getUnlockedFill());
        color(resolved::setUnlockedStroke, colors.getUnlockedStroke());
        color(resolved::setExcludedFill, colors.getExcludedFill());
        color(resolved::setExcludedStroke, colors.getExcludedStroke());
        return resolved;
    }

    private static void color(Consumer<Color> setter, Integer argb) {
        if (argb != null) {
            setter.accept(new Color(argb));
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
        element.registerEvent(PreRenderEvent.class, event -> element.tick(Enginex.getPartialTicks()));

        element.setInteractive(true);
        element.registerEvent(PreRenderEvent.class, event -> {
            if (element.isHover()) {
                QuestTooltip.update(quest);
            }
        });
        element.registerEvent(MouseLeftReleaseEvent.class, event -> {

        });

        return element;
    }

    /**
     * The graph nodes of the loaded branch, which is what the background derives its halos
     * and its stencil mask from. The container hands back whatever the node factory built,
     * so an element that is not a graph node is dropped here.
     */
    private List<GraphNodeElement> graphNodes() {
        List<GraphNodeElement> nodes = new ArrayList<>();
        for (AbstractElement<?> element : nodeContainer.getNodeElements()) {
            if (element instanceof GraphNodeElement) {
                nodes.add((GraphNodeElement) element);
            }
        }
        return nodes;
    }

    /**
     * Builds the links of the branch that just opened. A link holds the two node elements
     * and the colours the style resolves for their states, so nothing about it changes
     * while the branch is on screen and it is built once instead of per frame.
     */
    private void buildLinks() {
        links.clear();
        for (DraggableContainer.Connection connection : nodeContainer.getConnections()) {
            AbstractElement<?> child = connection.getChild();
            AbstractElement<?> parent = connection.getParent();
            // A link joins two graph nodes, and the node factory is free to return
            // something else.
            if (nodeState(child) == null || nodeState(parent) == null) {
                continue;
            }
            GraphLink link = new GraphLink((GraphNodeElement) child, (GraphNodeElement) parent);
            link.refresh(style);
            links.add(link);
        }
    }

    /**
     * Advances the draw progress of the open branch and hands the visible links to the
     * renderer, which draws them all in one batch. The container's per-connection callback
     * is left unset: it would force one draw call per link.
     *
     * <p>Runs from the link pass inside the panned context, so the vertices below are raw
     * graph coordinates and the engine applies the camera and the clip around them — see
     * {@link DraggableContainer#setLinkPass(Consumer)}. {@code alpha} is the absolute alpha
     * of the surface being drawn into, handed over by that pass.
     */
    private void renderLinks(double alpha) {
        visibleLinks.clear();
        for (GraphLink link : links) {
            link.setProgress(linkProgress(link.getChild()));
            if (link.isVisible()) {
                visibleLinks.add(link);
            }
        }
        linkRenderer.render(visibleLinks, alpha);
    }

    /**
     * Hides the nodes the viewport has scrolled past, so a large tree does not pay
     * for the nodes nobody can see. Runs before the children are drawn, and before the
     * link pass: a link is visible while either of its nodes is, so a node culled after
     * the draw would leave its links on screen for a frame.
     */
    private void cullNodes() {
        V3 view = nodeContainer.getSize();
        V3 canvasPos = nodeContainer.getContextPos();
        V3 contextScale = nodeContainer.getContextScale();
        if (view == null || canvasPos == null || contextScale == null) {
            return;
        }
        double halfWidth = view.getX() / 2 + GraphNodeElement.CULL_MARGIN;
        double halfHeight = view.getY() / 2 + GraphNodeElement.CULL_MARGIN;
        double scale = contextScale.getX();
        for (AbstractElement<?> element : nodeContainer.getNodeElements()) {
            if (element instanceof GraphNodeElement) {
                ((GraphNodeElement) element).updateVisibility(halfWidth, halfHeight, canvasPos, scale);
            }
        }
    }

    private static GraphNodeState nodeState(AbstractElement<?> element) {
        if (element instanceof GraphNodeElement) {
            return ((GraphNodeElement) element).getState();
        }
        return null;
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
