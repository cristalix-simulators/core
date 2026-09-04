package dev.matswuuu.simulator.game.perk;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.perk.config.PerkConfig;
import dev.matswuuu.simulator.game.perk.config.PerkDefinition;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class PerkService {

    private final Set<PerkProvider<?>> perkProviders = new HashSet<>();

    public PerkService(GameObjectService gameObjectService,
                       ConfigSupplier<PerkConfig> perkConfig) {
        registerPerkProvider(simulatorPlayer -> {
            Map<String, Integer> purchasedDonate = simulatorPlayer.getPurchasedDonate();
            return perkConfig.get().getPerks().stream()
                    .filter(perk -> purchasedDonate.containsKey(perk.getName())) // Assume that Perk#getName == donate id
                    .map(perk -> gameObjectService.<Perk, PerkDefinition>create(perk.getName()))
                    .collect(Collectors.toSet());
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
