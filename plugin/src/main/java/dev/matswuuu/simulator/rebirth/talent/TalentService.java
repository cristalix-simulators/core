package dev.matswuuu.simulator.rebirth.talent;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.wada.talent.TalentManagerCustomizer;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthTalentNode;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.util.Humanizer;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.menu.tooltip.Tooltip;
import gg.cristalix.wada.component.menu.talent.data.TalentUpgradeResult;
import gg.cristalix.wada.component.menu.talent.data.TalentUpgradeStatus;
import gg.cristalix.wada.component.menu.talent.state.PlayerTalentState;
import gg.cristalix.wada.component.menu.talent.tree.TalentNode;
import gg.cristalix.wada.component.menu.talent.tree.TalentTree;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.text.StrBuilder;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

@Slf4j
public class TalentService {

    private static final String TREE_KEY = "rebirth_tree";

    private final TalentManagerCustomizer talentManager;
    private final RewardService rewardService;
    private final ConfigSupplier<RebirthConfig> rebirthConfig;
    @Getter
    private TalentTree talentTree;

    public TalentService(TalentManagerCustomizer talentManager,
                         RewardService rewardService,
                         ConfigSupplier<RebirthConfig> rebirthConfig) {
        this.talentManager = talentManager;
        this.rewardService = rewardService;
        this.rebirthConfig = rebirthConfig;
        initTree();
    }

    private void initTree() {
        this.talentTree = Objects.requireNonNull(talentManager.getTree(TREE_KEY), "No rebirth talent tree is configured");
        talentTree.getNodes().forEach(this::normalizeNode);
        talentTree.setUpgradeHandler((player, _) -> {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            return purchaseNode(simulatorPlayer);
        });
        talentTree.getButton("reset").onClick((player, _) -> {
            IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
            donateMenu.openItem(ResetRebirthTalentTreeDonateProcessor.DONATE_ID, player);
        });
    }

    private void normalizeNode(TalentNode uiNode) {
        RebirthTalentNode node = requireNode(uiNode.getNodeId());

        StringBuilder builder = new StringBuilder();
        for (Reward reward : node.getRewards()) {
            Description description = rewardService.getDescription(null, null, reward);
            builder.append("§r")
                    .append(description.getDisplayName())
                    .append(" - ")
                    .append(description.getInfo())
                    .append("\n");
        }

        Tooltip tooltip = Tooltip.builder()
                .title("Награда")
                .description(builder.toString())
                .build();
        uiNode.setTooltip(tooltip);
    }

    private int getUpgradePrice() {
        return 1;
    }

    private RebirthTalentNode requireNode(String nodeId) {
        RebirthTalentNode rebirthTalentNode = rebirthConfig.get().getTalentNodes().get(nodeId);
        if (rebirthTalentNode == null) {
            throw new IllegalStateException("No rebirth talent node found for id: %s".formatted(nodeId));
        }
        return rebirthTalentNode;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();

        PlayerTalentState talentState = talentTree.getState(player);
        talentState.setAvailablePoints(store.getRebirthPoints());
        store.getRanks().forEach(talentState::setRank);

        talentTree.setState(player, talentState);
        Wada.get().getMenuManager().open(talentTree, player);
    }

    private CompletableFuture<TalentUpgradeResult> purchaseNode(SimulatorPlayer simulatorPlayer) {
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        int rebirthPoints = rebirthStore.getRebirthPoints();
        int upgradePrice = getUpgradePrice();
        if (rebirthPoints < upgradePrice) {
            return CompletableFuture.completedFuture(TalentUpgradeResult.fail(TalentUpgradeStatus.NOT_ENOUGH_CURRENCY));
        }

        rebirthStore.setRebirthPoints(rebirthPoints - upgradePrice);
        return CompletableFuture.completedFuture(TalentUpgradeResult.ok());
    }

    public void upgradeNode(SimulatorPlayer simulatorPlayer,
                            String nodeId,
                            int newRank) {
        RebirthTalentNode node = requireNode(nodeId);
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        rebirthStore.addUpgrade(nodeId, newRank);

        rewardService.reward(node, simulatorPlayer);
        log.info("Upgraded talent node. playerId={}, nodeId={}, newRank={}",
                simulatorPlayer.getId(), nodeId, newRank);
    }

    public void resetTree(SimulatorPlayer simulatorPlayer) {
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        rebirthStore.getRanks().clear();

        int toReturn = rebirthStore.getTotalSpend();
        rebirthStore.setRebirthPoints(rebirthStore.getRebirthPoints() + toReturn);

        NotificationService.success(
                simulatorPlayer,
                "§7Дерево улучшений было сброшено, возращено §a%s§7 %s",
                toReturn,
                Humanizer.plural(toReturn, "очко", "очка", "очков")
        );
        log.info("Reset talent tree. playerId={}, returnedPoints={}, rebirthPoints={}",
                simulatorPlayer.getId(), toReturn, rebirthStore.getRebirthPoints());
    }

}
