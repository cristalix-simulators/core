package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.stat.StatService;

import java.util.UUID;

public class PetFactory implements GameObjectFactory<PetDefinition, Pet> {

    private final StatService statService;
    private final AwakeningService awakeningService;

    public PetFactory(StatService statService,
                      AwakeningService awakeningService) {
        this.statService = statService;
        this.awakeningService = awakeningService;
    }

    @Override
    public Class<?> getDefinitionType() {
        return PetDefinition.class;
    }

    @Override
    public Pet create(PetDefinition definition) {
        Pet pet = new Pet();
        pet.setId(UUID.randomUUID());
        pet.setName(definition.getName());
        pet.setStats(definition.getStats().random());
        normalize(definition, pet);
        return pet;
    }

    @Override
    public void normalize(PetDefinition definition, Pet pet) {
        if (definition.supports(pet)) {
            pet.setDisplayName(definition.getDisplayName());
            pet.setDescription(definition.getDescription());
            pet.setModelDisplay(definition.getModelDisplay());
            pet.setRarity(definition.getRarity());
            definition.getStats().normalize(pet.getStats());
            statService.enrich(pet);
            pet.setBaseStatUpgradePercent(awakeningService.getBaseStatUpgradePercent());
        }
    }

}
