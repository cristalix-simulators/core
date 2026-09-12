package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.graph.GraphLinkRenderer;
import dev.matswuuu.simulator.element.graph.GraphNodeElement;
import dev.matswuuu.simulator.element.graph.GraphNodeKind;
import dev.matswuuu.simulator.element.graph.GraphNodeState;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Requirement;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Reward;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public class QuestMenu extends AbstractMenu {

    private static final double REQUIREMENT_X = -160;
    private static final double REWARD_X = 160;
    private static final double ROW_SPACING = 90;

    private static final V3 QUEST_SIZE = new V3(96, 96);
    private static final V3 CHILD_SIZE = new V3(64, 64);

    private static final double TICK_STEP = 0.05;

    private final DraggableContainer<Object> container;
    private final GraphLinkRenderer linkRenderer = new GraphLinkRenderer();

    @Setter
    private Function<Requirement, AbstractElement<?>> requirementElementFactory = this::createRequirementElement;

    @Setter
    private Function<Reward, AbstractElement<?>> rewardElementFactory = this::createRewardElement;

    @Setter
    private Function<QuestData, AbstractElement<?>> questElementFactory = this::createQuestElement;

    public QuestMenu() {
        this.container = new DraggableContainer<>();
        container.setNodeFactory(this::createElement);
        container.setLineRenderer(this::renderLink);
        container.registerEvent(PreRenderEvent.class, event -> linkRenderer.tick(TICK_STEP));
        addChild(container);
    }

    @Override
    public AbstractGuiScreen setSize(V3 size) {
        container.setSize(size);
        return super.setSize(size);
    }

    public void setPayload(QuestMenuPayload payload) {
        List<Node<Object>> nodes = new ArrayList<>();
        for (QuestBranch branch : payload.getBranches()) {
            if (branch.getQuests() == null) {
                continue;
            }
            for (QuestData quest : branch.getQuests().values()) {
                addQuestNodes(nodes, quest);
            }
        }

        container.setNodes(nodes);
    }

    private void addQuestNodes(List<Node<Object>> nodes, QuestData quest) {
        List<String> children = new ArrayList<>();

        List<Requirement> requirements = quest.getRequirements();
        if (requirements != null) {
            for (int i = 0; i < requirements.size(); i++) {
                Requirement requirement = requirements.get(i);
                String nodeId = quest.getId() + ":req:" + i;
                nodes.add(node(nodeId, requirement, new V3(REQUIREMENT_X, i * ROW_SPACING), CHILD_SIZE));
                children.add(nodeId);
            }
        }

        List<Reward> rewards = quest.getRewards();
        if (rewards != null) {
            for (int i = 0; i < rewards.size(); i++) {
                Reward reward = rewards.get(i);
                String nodeId = quest.getId() + ":reward:" + i;
                nodes.add(node(nodeId, reward, new V3(REWARD_X, i * ROW_SPACING), CHILD_SIZE));
                children.add(nodeId);
            }
        }

        Node<Object> questNode = node(quest.getId(), quest, new V3(), QUEST_SIZE);
        questNode.setChildren(children);
        nodes.add(questNode);
    }

    private Node<Object> node(String id, Object data, V3 pos, V3 size) {
        Node<Object> node = new Node<>();
        node.setId(id);
        node.setData(data);
        node.setPos(pos);
        node.setSize(size);
        return node;
    }

    private AbstractElement<?> createElement(Object data) {
        if (data instanceof Requirement) {
            return requirementElementFactory.apply((Requirement) data);
        }
        if (data instanceof Reward) {
            return rewardElementFactory.apply((Reward) data);
        }
        if (data instanceof QuestData) {
            return questElementFactory.apply((QuestData) data);
        }
        return new Container();
    }

    private AbstractElement<?> createRequirementElement(Requirement requirement) {
        GraphNodeElement element = new GraphNodeElement()
                .setKind(GraphNodeKind.NORMAL)
                .setState(requirementState(requirement));
        attachTick(element);
        if (requirement.getDescription() != null) {
            Tooltip.add(element, () -> Tooltip.update(
                    requirement.getDescription().getDisplayName(),
                    Collections.<String>emptyList(),
                    requirement.getDescription().getInfo()
            ));
        }
        return element;
    }

    private AbstractElement<?> createRewardElement(Reward reward) {
        GraphNodeElement element = new GraphNodeElement()
                .setKind(GraphNodeKind.NOTABLE)
                .setState(GraphNodeState.AVAILABLE);
        attachTick(element);
        if (reward.getDescription() != null) {
            Tooltip.add(element, () -> Tooltip.update(
                    reward.getDescription().getDisplayName(),
                    Collections.<String>emptyList(),
                    reward.getDescription().getInfo()
            ));
        }
        return element;
    }

    private AbstractElement<?> createQuestElement(QuestData quest) {
        GraphNodeElement element = new GraphNodeElement()
                .setKind(GraphNodeKind.KEYSTONE)
                .setState(questState(quest));
        int total = quest.getRequirements() == null ? 0 : quest.getRequirements().size();
        if (total > 1) {
            element.setRank(countCompleted(quest), total);
        }
        attachTick(element);
        Tooltip.add(element, () -> Tooltip.update(
                quest.getId(),
                Collections.<String>emptyList(),
                null
        ));
        return element;
    }

    private void renderLink(AbstractElement<?> parent, AbstractElement<?> child) {
        V3 start = container.getNodeCenter(parent);
        V3 end = container.getNodeCenter(child);
        GraphLinkRenderer.Link link = new GraphLinkRenderer.Link(start.getX(), start.getY(), end.getX(), end.getY());
        link.fill = new Color(0.5, 0.5, 0.5, 0.62);
        link.stroke = new Color(0.1, 0.1, 0.1, 0.62);
        linkRenderer.renderLinks(Collections.singletonList(link), getAbsoluteAlpha(), 0.0);
    }

    private static void attachTick(GraphNodeElement element) {
        element.registerEvent(PreRenderEvent.class, event -> element.tick(TICK_STEP));
    }

    private static GraphNodeState requirementState(Requirement requirement) {
        double progress = requirement == null ? 0 : requirement.getProgress();
        if (progress >= 1) {
            return GraphNodeState.MAXED;
        }
        if (progress > 0) {
            return GraphNodeState.PARTIAL;
        }
        return GraphNodeState.LOCKED;
    }

    private static GraphNodeState questState(QuestData quest) {
        List<Requirement> requirements = quest == null ? null : quest.getRequirements();
        if (requirements == null || requirements.isEmpty()) {
            return GraphNodeState.AVAILABLE;
        }
        int completed = countCompleted(quest);
        if (completed >= requirements.size()) {
            return GraphNodeState.AFFORDABLE;
        }
        if (completed > 0) {
            return GraphNodeState.PARTIAL;
        }
        return GraphNodeState.LOCKED;
    }

    private static int countCompleted(QuestData quest) {
        int completed = 0;
        if (quest.getRequirements() != null) {
            for (Requirement requirement : quest.getRequirements()) {
                if (requirement != null && requirement.getProgress() >= 1) {
                    completed++;
                }
            }
        }
        return completed;
    }

}
