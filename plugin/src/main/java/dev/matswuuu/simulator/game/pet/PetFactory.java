package dev.matswuuu.simulator.game.pet;

import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.game.GameObjectFactory;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.StatService;
import dev.matswuuu.simulator.stat.Stats;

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
        return create(definition, null);
    }

    @Override
    public Pet create(PetDefinition definition, SimulatorPlayer simulatorPlayer) {
        double luck = simulatorPlayer == null
                ? 0
                : simulatorPlayer.getStatValue(Stats.LUCK, BigNumber.ZERO).toDouble();

        Pet pet = new Pet();
        pet.setId(UUID.randomUUID());
        pet.setName(definition.getName());
        pet.setRawStats(definition.getStats().random(luck));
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
            statService.normalize(pet, definition.getStats());
            pet.setBaseStatUpgradePercent(awakeningService.getBaseStatUpgradePercent());
        }
    }

}
