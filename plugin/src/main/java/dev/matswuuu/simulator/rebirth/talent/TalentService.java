package dev.matswuuu.simulator.rebirth.talent;

import dev.matswuuu.config.wada.talent.TalentManagerCustomizer;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import gg.cristalix.wada.component.menu.talent.data.TalentUpgradeResult;
import gg.cristalix.wada.component.menu.talent.data.TalentUpgradeStatus;
import gg.cristalix.wada.component.menu.talent.state.PlayerTalentState;
import gg.cristalix.wada.component.menu.talent.tree.TalentTree;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class TalentService {

    private static final String TREE_KEY = "rebirth_tree";

    private final TalentManagerCustomizer talentManager;
    private final SimulatorPlayerService<?> playerService;
    private TalentTree talentTree;

    public TalentService(TalentManagerCustomizer talentManager,
                         SimulatorPlayerService<?> playerService) {
        this.talentManager = talentManager;
        this.playerService = playerService;
        initTree();
    }

    private void initTree() {
        this.talentTree = Objects.requireNonNull(talentManager.getTree(TREE_KEY), "No rebirth talent tree is configured");
        talentTree.setUpgradeHandler((player, _) -> {
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            return upgrade(simulatorPlayer);
        });
    }

    private int getUpgradePrice() {
        return 1;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        Player player = simulatorPlayer.getPlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();

        PlayerTalentState talentState = new PlayerTalentState(store.getRebirthPoints());
        store.getRanks().forEach(talentState::setRank);
        seedPointsFromRebirth(simulatorPlayer, store);

        talentTree.setState(player, talentState);
        talentTree.open(List.of(player));
    }

    private CompletableFuture<TalentUpgradeResult> upgrade(SimulatorPlayer simulatorPlayer) {
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        int rebirthPoints = rebirthStore.getRebirthPoints();
        int upgradePrice = getUpgradePrice();
        if (rebirthPoints < upgradePrice) {
            return CompletableFuture.completedFuture(TalentUpgradeResult.fail(TalentUpgradeStatus.NOT_ENOUGH_CURRENCY));
        }



        rebirthStore.setRebirthPoints(rebirthPoints - upgradePrice);
        return CompletableFuture.completedFuture(TalentUpgradeResult.ok());
    }

    private void seedPointsFromRebirth(SimulatorPlayer simulatorPlayer, PlayerRebirthStore store) {
        if (store.getRebirthPoints() <= 0 && simulatorPlayer.getRebirthPoints() > 0) {
            store.setRebirthPoints(simulatorPlayer.getRebirthPoints());
        }
    }

    public void sync(Player player) {
        PlayerTalentState state = talentTree.getState(player);
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();
//        store.setAvailablePoints(state.getAvailablePoints());
        store.setRanks(new java.util.HashMap<>(state.getRanks()));
    }

    public void persistReset(Player player) {
        PlayerTalentState state = talentTree.getState(player);
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();
//        store.setAvailablePoints(state.getAvailablePoints() + state.getSpentPoints());
        store.setRanks(new java.util.HashMap<>());
    }

}
