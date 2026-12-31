package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.perk.config.PerkDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.*;
import java.util.stream.Collectors;

public class PerkService {

    private final Set<PerkProvider<?>> perkProviders = new HashSet<>();
    private final GameObjectService gameObjectService;

    public PerkService(GameObjectService gameObjectService) {
        this.gameObjectService = gameObjectService;
        registerPerkProvider(simulatorPlayer ->
                simulatorPlayer.getPurchasedDonate().keySet().stream()
                        .map(gameObjectService::getDefinition)
                        .filter(Optional::isPresent)
                        .map(Optional::get)
                        .filter(definition -> definition.getClass() == PerkDefinition.class)
                        .map(perkDefinition -> gameObjectService.<PerkDefinition, Perk>create((PerkDefinition) perkDefinition))
                        .collect(Collectors.toSet())
        );
        registerPerkProvider(simulatorPlayer -> {
            if (!simulatorPlayer.isVip()) {
                return Collections.emptySet();
            }

            VipPerk vipPerk = gameObjectService.create("vip-perk");
            vipPerk.setEndTime(simulatorPlayer.getVipEndTime());
            return Set.of(vipPerk);
        });
    }

    public void registerPerkProvider(PerkProvider<?> perkProvider) {
        perkProviders.add(perkProvider);
    }

    /**
     * Unlocks a perk for the player without a purchase.
     *
     * <p>The unlock is stored where a bought perk is stored, so {@link #initializePerks} rebuilds it
     * on every join and nothing else has to know it was not bought. Idempotent: the unlock is kept
     * once, and a repeated call changes nothing.
     *
     * @return {@code true} if the perk was newly unlocked, {@code false} if the player already had it
     * or the name is not a configured perk
     */
    public boolean grant(SimulatorPlayer simulatorPlayer, String perkName) {
        boolean isPerk = gameObjectService.getDefinition(perkName)
                .filter(definition -> definition.getClass() == PerkDefinition.class)
                .isPresent();
        if (!isPerk) {
            return false;
        }
        if (simulatorPlayer.getPurchasedDonate().putIfAbsent(perkName, 1) != null) {
            return false;
        }

        initializePerks(simulatorPlayer);
        simulatorPlayer.invalidateStatCache();
        return true;
    }

    @SuppressWarnings({"unchecked"})
    public void initializePerks(SimulatorPlayer simulatorPlayer) {
        Set<Perk> perks = simulatorPlayer.getPerks();
        perks.clear();
        perkProviders.stream()
                .flatMap(perkProvider ->
                        ((PerkProvider<SimulatorPlayer>) perkProvider).createPerks(simulatorPlayer).stream())
                .filter(Objects::nonNull)
                .forEach(perks::add);
    }

}
