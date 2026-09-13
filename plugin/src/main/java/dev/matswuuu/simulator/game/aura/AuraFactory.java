package dev.matswuuu.simulator.game.aura;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;
import dev.matswuuu.simulator.stat.StatService;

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
        Aura aura = new Aura();
        aura.setId(UUID.randomUUID());
        aura.setName(definition.getName());
        aura.setStats(definition.getStats().random());
        normalize(definition, aura);
        return aura;
    }

    @Override
    public void normalize(AuraDefinition definition, Aura aura) {
        if (definition.supports(aura)) {
            aura.setDisplayName(definition.getDisplayName());
            aura.setDescription(definition.getDescription());
            aura.setTextureDisplay(definition.getTextureDisplay());
            aura.setRarity(definition.getRarity());
            definition.getStats().normalize(aura.getStats());
            statService.enrich(aura);
            aura.setBaseStatUpgradePercent(awakeningService.getBaseStatUpgradePercent());
        }
    }

}
