package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.pet.Pet;

public class PetFactory implements GameObjectFactory<PetDefinition, Pet> {

    @Override
    public Class<?> getDefinitionType() {
        return PetDefinition.class;
    }

    @Override
    public Pet create(PetDefinition definition) {
        Pet pet = new Pet();
        pet.setName(definition.getName());
        pet.setRarity(definition.getRarity());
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
            definition.getStats().normalize(pet.getStats());
        }
    }

}
