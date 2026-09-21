package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;

public record GlossaryCategory(String id,
                               String displayName,
                               Class<? extends GameObjectDefinition<?>> definitionClass) {

    public static final GlossaryCategory PET = new GlossaryCategory("pet", "Питомцы", PetDefinition.class);
    public static final GlossaryCategory AURA = new GlossaryCategory("aura", "Ауры", AuraDefinition.class);

}
