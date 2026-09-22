package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.perk.config.PerkDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.*;
import java.util.stream.Collectors;

public class PerkService {

    private final Set<PerkProvider<?>> perkProviders = new HashSet<>();

    public PerkService(GameObjectService gameObjectService) {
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
