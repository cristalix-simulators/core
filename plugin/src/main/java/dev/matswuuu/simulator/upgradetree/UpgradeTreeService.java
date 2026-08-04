package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.upgradetree.config.UpgradeTreeConfig;
import dev.matswuuu.simulator.upgradetree.config.UpgradeTreeConfig.UpgradeTreeNodeConfig;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class UpgradeTreeService {

    private final ConfigSupplier<UpgradeTreeConfig> config;
    private final SimulatorPlayerService<?> playerService;
    private final MessageService messageService;

    public UpgradeTreeService(ConfigSupplier<UpgradeTreeConfig> config,
                              SimulatorPlayerService<?> playerService,
                              MessageService messageService) {
        this.config = config;
        this.playerService = playerService;
        this.messageService = messageService;
    }

    public void open(Player player) {
        messageService.send(player, UpgradeTreePayload.OPEN_CHANNEL, buildOpenPayload(player));
    }

    public void upgrade(Player player, String nodeId) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        UpgradeTreeConfig treeConfig = config.get();
        UpgradeTreeNodeConfig node = findNode(treeConfig, nodeId);
        if (node == null) {
            return;
        }

        Collection<String> purchased = simulatorPlayer.getRebirthStore().getUnlockedNodes();
        if (purchased.contains(nodeId)) {
            return;
        }

        if (!playerService.hasEnoughItems(simulatorPlayer, node.getCost())) {
            throw new IllegalStateException("Player has not enough resources to purchase upgrade %s".formatted(nodeId));
        }

        playerService.takeItems(simulatorPlayer, node.getCost());
        playerService.addItems(simulatorPlayer, node.getReward());

        purchased.add(nodeId);
        sendState(player, treeConfig, purchased);
    }

    public void reset(Player player) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        simulatorPlayer.getRebirthStore().getUnlockedNodes().clear();
        open(player);
    }

    private UpgradeTreePayload buildOpenPayload(Player player) {
        UpgradeTreeConfig treeConfig = config.get();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Collection<String> purchased = simulatorPlayer.getRebirthStore().getUnlockedNodes();
        UpgradeTreePayload payload = new UpgradeTreePayload();
        payload.setColoredNodes(treeConfig.isColoredNodes());
        payload.setDescription(treeConfig.getDescription());
        payload.setResetButtonEnabled(treeConfig.isResetButtonEnabled());
        payload.setResetButtonActive(treeConfig.isResetButtonActive());
        payload.setNodes(treeConfig.getNodes().stream()
                .map(node -> toNode(node, purchased.contains(node.getId())))
                .collect(Collectors.toList()));
        return payload;
    }

    private void sendState(Player player, UpgradeTreeConfig treeConfig, Collection<String> purchased) {
        UpgradeTreePayload payload = new UpgradeTreePayload();
        payload.setResetButtonEnabled(treeConfig.isResetButtonEnabled());
        payload.setResetButtonActive(treeConfig.isResetButtonActive());
        payload.setNodes(treeConfig.getNodes().stream()
                .map(node -> toStateNode(node.getId(), purchased.contains(node.getId())))
                .collect(Collectors.toList()));
        messageService.send(player, UpgradeTreePayload.STATE_CHANNEL, payload);
    }

    private UpgradeTreeNode toNode(UpgradeTreeNodeConfig config, boolean upgraded) {
        UpgradeTreeNode node = new UpgradeTreeNode();
        node.setId(config.getId());
        node.setSize(config.getSize());
        node.setPos(config.getPos());
        node.setColor(config.getColor().getDecimal());
        node.setDescription(config.getDescription());
        node.setAnyParentUpgrade(config.isAnyParentUpgrade());
        node.setUpgraded(upgraded);
        node.setDisplay(config.getDisplay());
        node.setParents(config.getParents() == null ? List.of() : List.copyOf(config.getParents()));
        return node;
    }

    private UpgradeTreeNode toStateNode(String id, boolean upgraded) {
        UpgradeTreeNode node = new UpgradeTreeNode();
        node.setId(id);
        node.setUpgraded(upgraded);
        return node;
    }

    private UpgradeTreeNodeConfig findNode(UpgradeTreeConfig treeConfig, String nodeId) {
        return treeConfig.getNodes().stream()
                .filter(node -> Objects.equals(node.getId(), nodeId))
                .findFirst()
                .orElse(null);
    }

}