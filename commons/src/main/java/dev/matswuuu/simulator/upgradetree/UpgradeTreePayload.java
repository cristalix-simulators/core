package dev.matswuuu.simulator.upgradetree;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@Data
public class UpgradeTreePayload {

    public static final String OPEN_CHANNEL = "sim:ut-open";
    public static final String STATE_CHANNEL = "sim:ut-state";
    public static final String UPGRADE_REQUEST_CHANNEL = "sim:ut-upgrade";
    public static final String RESET_REQUEST_CHANNEL = "sim:ut-reset";

    private boolean coloredNodes;
    private String description;
    private boolean resetButtonEnabled;
    private boolean resetButtonActive;
    private List<UpgradeTreeNode> nodes;
    private String nodeId;

    public UpgradeTreePayload(String nodeId) {
        this.nodeId = nodeId;
    }

}