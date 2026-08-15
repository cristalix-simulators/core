package dev.matswuuu.simulator.upgradetree;

import gg.cristalix.enginex.element.AbstractElement;
import lombok.Getter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TreeData {

    private final List<UpgradeTreeNode> nodes;
    private final Map<String, UpgradeElement> elements = new HashMap<>();
    @Getter
    private boolean coloredLines;
    @Getter
    private String description;
    @Getter
    private boolean resetButtonEnabled;
    @Getter
    private boolean resetButtonActive;

    public TreeData(List<UpgradeTreeNode> nodes, boolean coloredLines, String description) {
        this.nodes = nodes;
        this.coloredLines = coloredLines;
        this.description = description;
        for (UpgradeTreeNode node : nodes) {
            UpgradeElement element = new UpgradeElement(node, coloredLines);
            elements.put(node.getId(), element);
        }
        for (UpgradeElement element : elements.values()) {
            element.updateParentsFromMap(elements);
        }
    }

    public List<UpgradeTreeNode> getNodes() {
        return nodes;
    }

    public void updateState(UpgradeTreePayload payload) {
        if (payload.getNodes() != null) {
            for (UpgradeTreeNode node : payload.getNodes()) {
                UpgradeElement element = elements.get(node.getId());
                if (element != null) {
                    element.setUpgraded(node.isUpgraded());
                }
            }
        }
        this.resetButtonEnabled = payload.isResetButtonEnabled();
        this.resetButtonActive = payload.isResetButtonActive();
    }

    public int countUpgraded() {
        int count = 0;
        for (UpgradeElement element : elements.values()) {
            count += element.isUpgraded() ? 1 : 0;
        }
        return count;
    }

    public AbstractElement<?>[] getElements() {
        return elements.values().toArray(new AbstractElement<?>[0]);
    }

    public UpgradeElement getElementById(String id) {
        return elements.get(id);
    }

    public int getElementsCount() {
        return elements.size();
    }

}