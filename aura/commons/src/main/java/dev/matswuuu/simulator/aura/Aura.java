package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.HasStats;
import lombok.Data;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
public class Aura implements IdentifiableGameObject, HasRarity, HasStats {

    public static final TypeRegistry<Aura> REGISTRY = new TypeRegistry<>(Aura.class, map -> {
        map.put("aura", Aura.class);
    });

    private final UUID id = UUID.randomUUID();
    private String name;
    private Rarity rarity;
    private Set<Stat> stats;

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

}
