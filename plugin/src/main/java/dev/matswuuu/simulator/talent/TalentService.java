package dev.matswuuu.simulator.talent;

import dev.matswuuu.config.wada.talent.TalentManagerCustomizer;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import gg.cristalix.wada.component.menu.talent.state.PlayerTalentState;
import gg.cristalix.wada.component.menu.talent.tree.TalentTree;
import org.bukkit.entity.Player;

import java.util.Optional;

public class TalentService {

    private static final String TREE_KEY = "rebirth_tree";

    private final TalentManagerCustomizer talentManager;
    private final SimulatorPlayerService<?> playerService;

    public TalentService(TalentManagerCustomizer talentManager,
                         SimulatorPlayerService<?> playerService) {
        this.talentManager = talentManager;
        this.playerService = playerService;
    }

    private TalentTree requireTree() {
        TalentTree tree = talentManager.getTree(TREE_KEY);
        if (tree == null) {
            throw new IllegalStateException("No rebirth talent tree is configured");
        }
        return tree;
    }

    public void open(Player player) {
        TalentTree tree = requireTree();

        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();

        PlayerTalentState state = new PlayerTalentState(store.getRebirthPoints());
        store.getRanks().forEach(state::setRank);
        seedPointsFromRebirth(simulatorPlayer, store);

        tree.setState(player, state);
        tree.open(java.util.List.of(player));
    }

    private void seedPointsFromRebirth(SimulatorPlayer simulatorPlayer, PlayerRebirthStore store) {
        if (store.getRebirthPoints() <= 0 && simulatorPlayer.getRebirthPoints() > 0) {
            store.setRebirthPoints(simulatorPlayer.getRebirthPoints());
        }
    }

    public void sync(Player player) {
        TalentTree tree = requireTree();

        PlayerTalentState state = tree.getState(player);
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();
//        store.setAvailablePoints(state.getAvailablePoints());
        store.setRanks(new java.util.HashMap<>(state.getRanks()));
    }

    public void persistReset(Player player) {
        TalentTree tree = requireTree();

        PlayerTalentState state = tree.getState(player);
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        PlayerRebirthStore store = simulatorPlayer.getRebirthStore();
//        store.setAvailablePoints(state.getAvailablePoints() + state.getSpentPoints());
        store.setRanks(new java.util.HashMap<>());
    }

}
