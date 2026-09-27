package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.graph.GraphBackgroundElement;
import dev.matswuuu.simulator.element.graph.GraphBackgroundMode;
import dev.matswuuu.simulator.element.graph.GraphLinkColors;
import dev.matswuuu.simulator.element.graph.GraphLinkRenderer;
import dev.matswuuu.simulator.element.graph.GraphNodeElement;
import dev.matswuuu.simulator.element.graph.GraphNodeFrames;
import dev.matswuuu.simulator.element.graph.GraphNodeKind;
import dev.matswuuu.simulator.element.graph.GraphNodeState;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.quest.payload.MenuSettings;
import dev.matswuuu.simulator.quest.payload.NodeSettings;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Requirement;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Reward;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

public class QuestMenu extends AbstractMenu {

    private static final V3 QUEST_SIZE = new V3(32, 32);
    private static final double TICK_STEP = 0.05;
    private static final double NODE_OPEN_DURATION = 0.18;
    private static final double NODE_OPEN_STAGGER = 0.02;
    private static final double NODE_CLOSE_DURATION = 0.1;

    private final DraggableContainer<Object> container;
    private final GraphBackgroundElement background = new GraphBackgroundElement();
    private final GraphLinkRenderer linkRenderer = new GraphLinkRenderer();
    private GraphLinkColors linkColors;
    private Map<String, GraphNodeState> nodeStates = Collections.emptyMap();

    @Setter
    private Function<QuestData, AbstractElement<?>> questElementFactory = this::createQuestElement;

    public QuestMenu() {
        this.container = new DraggableContainer<>();
        container.setNodeFactory(data -> questElementFactory.apply((QuestData) data));
        container.setLineRenderer(this::renderLink);
        container.registerEvent(PreRenderEvent.class, event -> linkRenderer.tick(TICK_STEP));
        background.registerEvent(PreRenderEvent.class, event -> {
            V3 contextPos = container.getContextPos();
            if (contextPos != null) {
                background.setTreeOffset(new V3(contextPos.getX(), contextPos.getY()));
            }
            V3 contextScale = container.getContextScale();
            if (contextScale != null) {
                background.setZoom(contextScale.getX());
            }
            background.tick(TICK_STEP);
        });
        addChild(background, container);
    }

    @Override
    public AbstractGuiScreen setSize(V3 size) {
        background.setSize(size);
        container.setSize(size);
        return super.setSize(size);
    }

    @Override
    protected void animationOpen() {
        super.animationOpen();
        List<AbstractElement<?>> nodes = container.getNodeElements();
        for (int i = 0; i < nodes.size(); i++) {
            double delay = i * NODE_OPEN_STAGGER;
            animateNodeOpen(nodes.get(i), delay);
        }
    }

    @Override
    protected void animationClose() {
        super.animationClose();
        for (AbstractElement<?> node : container.getNodeElements()) {
            animateNodeClose(node);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void animateNodeOpen(AbstractElement<?> node, double delay) {
        node.setScale(new V3(0, 0, 1));
        SimpleAnimation.playScale(
                (AbstractElement) node,
                new V3(1, 1),
                NODE_OPEN_DURATION,
                delay,
                EasingFunc.EASE_OUT_CIRC
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void animateNodeClose(AbstractElement<?> node) {
        SimpleAnimation.playScale(
                (AbstractElement) node,
                new V3(0, 0),
                NODE_CLOSE_DURATION,
                EasingFunc.EASE_OUT_CIRC
        );
    }

    public void setPayload(QuestMenuPayload payload) {
        List<Node<Object>> nodes = new ArrayList<>();
//        for (QuestBranch branch : payload.getBranches()) {
//            for (QuestData quest : branch.getQuests().values()) {
//                Node<Object> questNode = node(quest.getId(), quest, new V3(), QUEST_SIZE);
//                questNode.setParents(quest.getParents());
//                nodes.add(questNode);
//            }
//        }

        payload.getBranches().stream()
                .filter(branch -> branch.getDisplayName().equals("Лунный аванпост"))
                .findAny()
                .ifPresent(branch -> {
                    nodeStates = resolveStates(branch.getQuests());
                    for (QuestData quest : branch.getQuests().values()) {
                        Node<Object> node = new Node<>();
                        node.setId(quest.getId());
                        node.setData(quest);
                        NodeSettings nodeSettings = quest.getNodeSettings();
                        double[] pos = nodeSettings == null ? null : nodeSettings.getPos();
                        if (pos != null && pos.length > 0) {
                            node.setPos(MessageUtils.from(pos));
                        }
                        double[] rotation = nodeSettings == null ? null : nodeSettings.getRotation();
                        if (rotation != null && rotation.length > 0) {
                            node.setRotation(MessageUtils.from(rotation));
                        }
                        node.setSize(QUEST_SIZE);
                        node.setParents(quest.getParents());
                        nodes.add(node);
                    }
                });

        container.setNodes(nodes);
        applySettings(payload.getSettings());
    }

    private void applySettings(MenuSettings settings) {
        background.setBackgroundTexture(texturePath(settings.getBackgroundTexture()));
        background.setBackgroundMode(parseBackgroundMode(settings.getBackgroundMode()));
        background.setBackgroundParallax(settings.getBackgroundParallax());
        background.setBackgroundSourceSize(settings.getBackgroundWidth(), settings.getBackgroundHeight());
        background.setDecorTextures(settings.getDecorTextures());
        background.setDecorCount(settings.getDecorCount());
        background.setDecorFrames(settings.getDecorFrames());
        background.setDottedBackground(settings.isDottedBackground());
        if (settings.getMaxScale() > settings.getMinScale() && settings.getMinScale() > 0) {
            container.setMinScale(settings.getMinScale());
            container.setMaxScale(settings.getMaxScale());
        }
        MenuSettings.LinkColors colors = settings.getLinkColors();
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

    private static void setNodeButtonColor(GraphNodeElement element, NodeSettings nodeSettings) {
        if (nodeSettings.getDefaultColor() == null || nodeSettings.getHoverColor() == null
                || nodeSettings.getActiveColor() == null || nodeSettings.getNonActiveColor() == null) {
            return;
        }
        element.setButtonColorInstant(new ButtonColor(
                new Color(nodeSettings.getDefaultColor()),
                new Color(nodeSettings.getHoverColor()),
                new Color(nodeSettings.getActiveColor()),
                new Color(nodeSettings.getNonActiveColor())
        ));
    }

    private static GraphBackgroundMode parseBackgroundMode(String mode) {
        if (mode == null || mode.isEmpty()) {
            return GraphBackgroundMode.FILL;
        }
        return GraphBackgroundMode.valueOf(mode);
    }

    private static String texturePath(TextureDisplay display) {
        if (display == null || !display.isValid()) {
            return null;
        }
        return display.getPath();
    }

    private AbstractElement<?> createQuestElement(QuestData quest) {
        GraphNodeElement element = new GraphNodeElement()
                .setKind(GraphNodeKind.NORMAL)
                .setState(nodeStates.get(quest.getId()));
        NodeSettings nodeSettings = quest.getNodeSettings();
        GraphNodeFrames frames = new GraphNodeFrames()
                .setLocked(texturePath(nodeSettings.getLocked()))
                .setExcluded(texturePath(nodeSettings.getExcluded()))
                .setAvailable(texturePath(nodeSettings.getAvailable()))
                .setAffordable(texturePath(nodeSettings.getAffordable()))
                .setUnlocked(texturePath(nodeSettings.getUnlocked()));
        if (!frames.isEmpty()) {
            element.setFrames(frames);
        }
        setNodeButtonColor(element, nodeSettings);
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
        V3 start = container.getNodeCenter(parent);
        V3 end = container.getNodeCenter(child);
        GraphLinkRenderer.Link link = new GraphLinkRenderer.Link(start.getX(), start.getY(), end.getX(), end.getY());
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
        if (isQuestDone(quest)) {
            return GraphNodeState.MAXED;
        }
        List<String> parents = quest.getParents();
        boolean parentsDone = parents.stream()
                .map(quests::get)
                .allMatch(parent -> parent != null && isQuestDone(parent));
        return parentsDone ? GraphNodeState.AVAILABLE : GraphNodeState.LOCKED;
    }

    private static boolean isQuestDone(QuestData quest) {
        return quest.getRequirements().stream()
                .allMatch(requirement -> requirement.getProgress() >= 1);
    }

}
