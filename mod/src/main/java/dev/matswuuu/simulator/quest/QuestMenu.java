package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.quest.requirement.QuestRequirement;
import dev.matswuuu.simulator.quest.reward.QuestReward;
import dev.xdark.clientapi.game.Minecraft;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.V3;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class QuestMenu extends AbstractMenu {

    private static final double REQUIREMENT_X = -160;
    private static final double REWARD_X = 160;
    private static final double ROW_SPACING = 90;

    private final DraggableContainer<Object> container;

    @Setter
    private Function<QuestRequirement, AbstractElement<?>> requirementElementFactory = requirement -> new Text(requirement.getId());
    @Setter
    private Function<QuestReward, AbstractElement<?>> rewardElementFactory = reward -> new Text(reward.getId());

    public QuestMenu() {
        this.container = new DraggableContainer<>();
        container.setSize(getSize());
        container.setNodeFactory(this::createElement);
        container.setSize(getSize());
        addChild(container);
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

        List<QuestRequirement> requirements = quest.getRequirements();
        if (requirements != null) {
            for (int i = 0; i < requirements.size(); i++) {
                QuestRequirement requirement = requirements.get(i);
                nodes.add(node(requirement.getId(), requirement, new V3(REQUIREMENT_X, i * ROW_SPACING)));
                children.add(requirement.getId());
            }
        }

        List<QuestReward> rewards = quest.getRewards();
        if (rewards != null) {
            for (int i = 0; i < rewards.size(); i++) {
                QuestReward reward = rewards.get(i);
                nodes.add(node(reward.getId(), reward, new V3(REWARD_X, i * ROW_SPACING)));
                children.add(reward.getId());
            }
        }

        Node<Object> questNode = node(quest.getId(), quest, new V3());
        questNode.setChildren(children);
        nodes.add(questNode);
    }

    private Node<Object> node(String id, Object data, V3 pos) {
        Node<Object> node = new Node<>();
        node.setId(id);
        node.setData(data);
        node.setPos(pos);
        return node;
    }

    private AbstractElement<?> createElement(Object data) {
        if (data instanceof QuestRequirement) {
            return requirementElementFactory.apply((QuestRequirement) data);
        }
        if (data instanceof QuestReward) {
            return rewardElementFactory.apply((QuestReward) data);
        }
        return new Container();
    }

}
