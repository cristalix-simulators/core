package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.pet.PetDefinition;

public record GlossaryCategory(String id,
                               String displayKey,
                               Class<? extends GameObjectDefinition<?>> definitionClass) {

    public static final GlossaryCategory PET = new GlossaryCategory("pet", SimulatorI18n.GLOSSARY_CATEGORY_PET, PetDefinition.class);
    public static final GlossaryCategory AURA = new GlossaryCategory("aura", SimulatorI18n.GLOSSARY_CATEGORY_AURA, AuraDefinition.class);

    public String displayName() {
        return SimulatorI18n.of(displayKey);
    }

}
