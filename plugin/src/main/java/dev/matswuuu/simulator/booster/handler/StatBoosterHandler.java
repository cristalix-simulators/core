package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatProvider;
import dev.matswuuu.simulator.stat.StatService;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public abstract class StatBoosterHandler implements BoosterHandler {

    private final StatService statService;
    private final Supplier<Collection<Booster>> activeBoosters;
    private final Map<UUID, BoosterStatProvider> providers = new ConcurrentHashMap<>();

    public StatBoosterHandler(StatService statService,
                              Supplier<Collection<Booster>> activeBoosters) {
        this.statService = statService;
        this.activeBoosters = activeBoosters;
    }

    public void registerProvider(SimulatorPlayer simulatorPlayer) {
        providers.computeIfAbsent(simulatorPlayer.getId(), playerId -> {
            BoosterStatProvider provider = new BoosterStatProvider(playerId, getBoosterType());
            simulatorPlayer.registerStatProvider(provider);
            return provider;
        });
    }

    public void invalidateProvider(SimulatorPlayer simulatorPlayer) {
        providers.remove(simulatorPlayer.getId());
    }

    @Override
    public void applyBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        simulatorPlayer.invalidateStatCache(Set.of(booster.getBuff()));
    }

    @Override
    public void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        simulatorPlayer.invalidateStatCache(Set.of(booster.getBuff()));
    }

    protected Stat createBonusStat(Booster booster) {
        Stat stat = statService.requireStatDefinition(booster.getBuff()).createStat();
        stat.setName(booster.getBuff());
        stat.setValue(booster.getValue());
        return stat;
    }

    private class BoosterStatProvider implements StatProvider {

        private final UUID playerId;
        private final Booster.Type boosterType;

        BoosterStatProvider(UUID playerId, Booster.Type boosterType) {
            this.playerId = playerId;
            this.boosterType = boosterType;
        }

        @Override
        public Collection<Stat> getStats() {
            return activeBoosters.get().stream()
                    .filter(booster -> booster.getType() == boosterType)
                    .filter(booster -> boosterType != Booster.Type.LOCAL || booster.getBuyer().equals(playerId))
                    .map(StatBoosterHandler.this::createBonusStat)
                    .toList();
        }

    }

}
