package dev.matswuuu.simulator.rebirth.talent;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.wada.talent.TalentManagerCustomizer;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthTalentNode;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.util.Humanizer;
import dev.matswuuu.wada.WadaAddons;
import dev.matswuuu.wada.menu.donate.IDonateMenuModule;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.menu.tooltip.Tooltip;
import gg.cristalix.wada.component.menu.talent.state.PlayerTalentState;
import gg.cristalix.wada.component.menu.talent.tree.TalentNode;
import gg.cristalix.wada.component.menu.talent.tree.TalentTree;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
        talentTree.getButton("reset").onClick((player, _) -> {
            IDonateMenuModule donateMenu = WadaAddons.get().getMenuManager().getDonateMenu();
            donateMenu.openItem(ResetRebirthTalentTreeDonateProcessor.DONATE_ID, player);
        });

        // The tree owns the balance (validateUpgrade/applyUpgrade) and the store only mirrors
        // it, so no upgrade handler is needed. With usePoints=false the tree skips the cost
        // check and charges nothing, making every node free, so fail fast on startup.
        if (!talentTree.getRules().isUsePoints()) {
            throw new IllegalStateException("The rebirth talent tree requires rules.usePoints=true");
        }
    }

    private void normalizeNode(TalentNode uiNode) {
        RebirthTalentNode node = requireNode(uiNode.getNodeId());
        String description = uiNode.getDescription();
        if (StringUtils.isBlank(description)) {
            description = rewardSummary(rewardService, node.getRewards());
        }

        Tooltip.Builder tooltip = Tooltip.builder().title(uiNode.getTitle());
        if (StringUtils.isNotBlank(description)) {
            tooltip.description(SimulatorI18n.REBIRTH_TALENT_REWARD_LABEL, description);
        }
        uiNode.setTooltip(tooltip.build());
    }

    /**
     * The tooltip body for a node's rewards: one line per reward, in the order the config lists them,
     * and nothing for a reward that cannot be described.
     *
     * <p>A stat reward goes through {@link Stat#getWithName()}, which is how {@code StatBoosterItem},
     * {@code HasStats#getDisplayStats()} and the rest of the game render a stat, so a talent reads
     * the same as everything else — name and value both, where this used to show the name alone and
     * leave "speed" with no mention of the ten percent it grants.
     *
     * <p>A reward whose handler reports no display name is dropped rather than joined as a blank line,
     * which is its own kind of wrong. Both this and {@link #rewardLine} take the service as an
     * argument instead of reading the field so they stay reachable without a talent tree: the tree
     * is a Wada object that only exists on a running server, and this is the part that has to be
     * right about text.
     */
    static String rewardSummary(RewardService rewardService, List<Reward> rewards) {
        StringJoiner joiner = new StringJoiner("\n");
        for (Reward reward : rewards) {
            String line = rewardLine(rewardService, reward);
            if (!line.isEmpty()) {
                joiner.add(line);
            }
        }
        return joiner.toString();
    }

    private static String rewardLine(RewardService rewardService, Reward reward) {
        if (reward instanceof StatReward statReward) {
            Stat stat = statReward.getStat();
            if (StringUtils.isNotBlank(stat.getDisplayName())) {
                return stat.getWithName();
            }
            return SimulatorI18n.of(
                    SimulatorI18n.STAT_WITH_NAME,
                    stat.getName(),
                    stat.getColor() + stat.getDisplayValue()
            );
        }

        String displayName = rewardService.getDescription(null, null, reward).getDisplayName();
        return StringUtils.defaultIfBlank(displayName, "");
    }

    private Optional<RebirthTalentNode> getNode(String nodeId) {
        return Optional.ofNullable(rebirthConfig.get().getTalentNodes().get(nodeId));
    }

    private RebirthTalentNode requireNode(String nodeId) {
        return getNode(nodeId)
                .orElseThrow(() -> new IllegalStateException("No rebirth talent node found for id: %s".formatted(nodeId)));
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();

        // The store is the source of truth on open: the tree may still hold ranks and points
        // from an earlier session. Build a fresh state instead of mutating the live object
        // getState() returns, which survives a relog and would drag stale purchases back in.
        PlayerTalentState talentState = new PlayerTalentState(store.getRebirthPoints());
        store.getRanks().forEach(talentState::setRank);

        talentTree.setState(player, talentState);
        Wada.get().getMenuManager().open(talentTree, player);
    }

    public void upgradeNode(SimulatorPlayer simulatorPlayer,
                            String nodeId,
                            int newRank) {
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();

        // The tree already charged this in applyUpgrade before firing the event. Debit the
        // same cost here as a delta rather than copying its balance: a rebirth grant can land
        // while the menu is open, and a copy would silently erase it. Anything that can throw
        // must stay above, or the points are spent with no store record and open() would then
        // restore the old balance.
        int cost = talentTree.getNode(nodeId).getCostForRank(newRank);
        rebirthStore.setRebirthPoints(rebirthStore.getRebirthPoints() - cost);
        rebirthStore.addUpgrade(nodeId, newRank);

        RebirthTalentNode node = requireNode(nodeId);
        rewardService.reward(
                node.getRewards().stream().filter(Reward::isOneTime).toList(),
                simulatorPlayer
        );
        simulatorPlayer.invalidateStatCache();
        log.info("Upgraded talent node. playerId={}, nodeId={}, newRank={}, cost={}, rebirthPoints={}",
                simulatorPlayer.getId(), nodeId, newRank, cost, rebirthStore.getRebirthPoints());
    }

    public void registerStatProvider(SimulatorPlayer simulatorPlayer) {
        RebirthTalentStatProvider provider =
                new RebirthTalentStatProvider(simulatorPlayer.getRebirthStore(), rebirthConfig);
        simulatorPlayer.registerStatProvider(provider);
    }

    public void resetTree(SimulatorPlayer simulatorPlayer) {
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        int toReturn = rebirthStore.resetRanks(this::costForRank);

        simulatorPlayer.invalidateStatCache();
        NotificationService.success(
                simulatorPlayer,
                SimulatorI18n.REBIRTH_TALENT_RESET_SUCCESS,
                toReturn,
                SimulatorI18n.of(Humanizer.plural(
                        toReturn,
                        SimulatorI18n.REBIRTH_TALENT_POINT_ONE,
                        SimulatorI18n.REBIRTH_TALENT_POINT_FEW,
                        SimulatorI18n.REBIRTH_TALENT_POINT_MANY
                ))
        );
        log.info("Reset talent tree. playerId={}, returnedPoints={}, rebirthPoints={}",
                simulatorPlayer.getId(), toReturn, rebirthStore.getRebirthPoints());
    }

    /**
     * Points the recorded ranks are worth, which is what a reset would hand back right now.
     *
     * <p>Reads the store rather than the tree's own state: the store is what {@link #open} rebuilds
     * the tree from, so it stays the truth about the player even when the tree is closed or the player
     * has relogged since the last purchase.
     */
    public int getSpentPoints(SimulatorPlayer simulatorPlayer) {
        return simulatorPlayer.getRebirthStore().getTotalSpend(this::costForRank);
    }

    /**
     * What one rank of one node cost, the same call that {@link #upgradeNode} debits.
     *
     * <p>A node the tree no longer knows is priced at 0, matching how Wada's own
     * {@code recalculateSpent} treats it: a node removed from the config has no price to refund, and it
     * must not stop the rest of the tree from being reset.
     */
    private int costForRank(String nodeId, int rank) {
        TalentNode node = talentTree.getNode(nodeId);
        return node != null ? node.getCostForRank(rank) : 0;
    }

}
