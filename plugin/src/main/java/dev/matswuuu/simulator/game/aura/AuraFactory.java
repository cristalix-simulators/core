package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.aura.AuraTextureDisplay;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.Stats;
import gg.cristalix.wada.component.aura.data.AuraTexture;

import java.util.Optional;
import java.util.UUID;

public class AuraFactory implements GameObjectFactory<AuraDefinition, Aura> {

    private final StatService statService;
    private final AwakeningService awakeningService;

    public AuraFactory(StatService statService,
                       AwakeningService awakeningService) {
        this.statService = statService;
        this.awakeningService = awakeningService;
    }

    @Override
    public Class<?> getDefinitionType() {
        return AuraDefinition.class;
    }

    @Override
    public Aura create(AuraDefinition definition) {
        return create(definition, null);
    }

    @Override
    public Aura create(AuraDefinition definition, SimulatorPlayer simulatorPlayer) {
        double luck = simulatorPlayer == null
                ? 0
                : simulatorPlayer.getStatValue(Stats.LUCK, BigNumber.ZERO).toDouble();

        Aura aura = new Aura();
        aura.setId(UUID.randomUUID());
        aura.setName(definition.getName());
        aura.setRawStats(definition.getStats().random(luck));
        normalize(definition, aura);
        return aura;
    }

    @Override
    public void normalize(AuraDefinition definition, Aura aura) {
        if (definition.supports(aura)) {
            aura.setDisplayName(definition.getDisplayName());
            aura.setDescription(definition.getDescription());
            aura.setTextureDisplay(resolveTexture(definition));
            aura.setRarity(definition.getRarity());
            statService.normalize(aura, definition.getStats());
            aura.setBaseStatUpgradePercent(awakeningService.getBaseStatUpgradePercent());
        }
    }

    private AuraTextureDisplay resolveTexture(AuraDefinition definition) {
        AuraTextureDisplay configDisplay = definition.getTextureDisplay();
        AuraTexture auraTexture = Optional.ofNullable(AuraTexture.getByName(configDisplay.getName()))
                .orElseGet(() -> new AuraTexture(configDisplay.getPath(), configDisplay.getHash()));
        if (auraTexture.getUrl() == null || auraTexture.getHash() == null) {
            throw new IllegalStateException(String.format("Invalid aura texture for: %s", definition.getName()));
        }

        AuraTextureDisplay resolved = configDisplay.copy();
        resolved.setPath(auraTexture.getUrl());
        resolved.setHash(auraTexture.getHash());
        return resolved;
    }

}
