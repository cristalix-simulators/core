package dev.matswuuu.simulator.pet;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.TextureDisplay;
import lombok.Data;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
public class Pet implements IdentifiableGameObject, HasRarity, HasStats {

    public static final String TYPE = "pet";
    public static final TypeRegistry<Pet> REGISTRY = new TypeRegistry<>(Pet.class, map -> {
        map.put(TYPE, Pet.class);
    });

    private UUID id;
    private String name;
    private Rarity rarity;
    private Set<Stat> stats;
    private TextureDisplay textureDisplay = new TextureDisplay();
    private ModelDisplay modelDisplay = new ModelDisplay();

    private transient String displayName;
    private transient String description;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public List<String> getExtraDescription() {
        return getDisplayStats();
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public Collection<Stat> getStats() {
        return stats;
    }

    @Override
    public TextureDisplay getTextureDisplay() {
        return textureDisplay;
    }

    @Override
    public ModelDisplay getModelDisplay() {
        return modelDisplay;
    }

}
