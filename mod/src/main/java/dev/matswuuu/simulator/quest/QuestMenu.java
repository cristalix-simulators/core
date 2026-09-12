package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tree.DraggableContainer;
import dev.matswuuu.simulator.element.tree.Node;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestBranch;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.QuestData;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Requirement;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload.Reward;
import dev.xdark.clientapi.game.Minecraft;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.screen.AbstractGuiScreen;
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
    private Function<Requirement, AbstractElement<?>> requirementElementFactory = requirement -> {
        new Text(requirement.getDescription().getDisplayName());
        return new CarvedRectangle()
                .setColor(Palette.BLUE)
                .setSize(new V3(32, 32));
    };

    @Setter
    private Function<Reward, AbstractElement<?>> rewardElementFactory = reward -> {
//        new Text(reward.getDescription().getDisplayName());
        return new CarvedRectangle()
                .setColor(Palette.RED)
                .setSize(new V3(32, 32));
    };

    public QuestMenu() {
        this.container = new DraggableContainer<>();
        container.setNodeFactory(this::createElement);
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
                nodes.add(node(nodeId, requirement, new V3(REQUIREMENT_X, i * ROW_SPACING)));
                children.add(nodeId);
            }
        }

        List<Reward> rewards = quest.getRewards();
        if (rewards != null) {
            for (int i = 0; i < rewards.size(); i++) {
                Reward reward = rewards.get(i);
                String nodeId = quest.getId() + ":reward:" + i;
                nodes.add(node(nodeId, reward, new V3(REWARD_X, i * ROW_SPACING)));
                children.add(nodeId);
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
        if (data instanceof Requirement) {
            return requirementElementFactory.apply((Requirement) data);
        }
        if (data instanceof Reward) {
            return rewardElementFactory.apply((Reward) data);
        }
        return new Container();
    }

}
