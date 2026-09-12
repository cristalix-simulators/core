package dev.matswuuu.simulator.booster.handler;

import dev.matswuuu.simulator.booster.Booster;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatProvider;
import dev.matswuuu.simulator.stat.StatService;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public abstract class StatBoosterHandler implements BoosterHandler {

    private final StatService statService;
    private final Map<String, Map<UUID, BonusStatProvider>> providers = new ConcurrentHashMap<>();

    public StatBoosterHandler(StatService statService) {
        this.statService = statService;
    }

    protected Stat createBonusStat(Booster booster) {
        Stat stat = statService.requireStatDefinition(booster.getBuff()).createStat();
        stat.setName(booster.getBuff());
        stat.setValue(booster.getValue());
        return stat;
    }

    @Override
    public void applyBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        BonusStatProvider provider = new BonusStatProvider(createBonusStat(booster));
        providers.computeIfAbsent(booster.getQueueId(), _ -> new ConcurrentHashMap<>())
                .put(simulatorPlayer.getId(), provider);
        simulatorPlayer.registerStatProvider(provider);
        simulatorPlayer.invalidateStatCache(Set.of(booster.getBuff()));
    }

    @Override
    public void removeBooster(SimulatorPlayer simulatorPlayer, Booster booster) {
        Map<UUID, BonusStatProvider> queueProviders = providers.get(booster.getQueueId());
        if (queueProviders == null) return;

        BonusStatProvider provider = queueProviders.remove(simulatorPlayer.getId());
        if (provider == null) return;

        provider.clear();
        simulatorPlayer.invalidateStatCache(Set.of(booster.getBuff()));
    }

    private static class BonusStatProvider implements StatProvider {

        private volatile Collection<Stat> stats;

        BonusStatProvider(Stat stat) {
            this.stats = Collections.singleton(stat);
        }

        void clear() {
            this.stats = Collections.emptySet();
        }

        @Override
        public Collection<Stat> getStats() {
            return stats;
        }

    }

}
