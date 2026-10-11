package dev.matswuuu.simulator.aura;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.awakening.Awakened;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public class Aura implements IdentifiableGameObject, HasRarity, HasStats, Awakened {

    public static final String TYPE = "aura";
    public static final TypeRegistry<Aura> REGISTRY = new TypeRegistry<>(Aura.class, map -> {
        map.put(TYPE, Aura.class);
    });

    private UUID id = UUID.randomUUID();
    private String name;
    private String displayName;
    private String description;
    private Rarity rarity;
    private TextureDisplay textureDisplay;
    private Set<Stat> stats = new LinkedHashSet<>();
    private boolean selected;
    private boolean locked;
    private int awakeningTimes;
    private double baseStatUpgradePercent;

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
    public String getDisplayNameColor() {
        return HasRarity.super.getDisplayNameColor();
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public List<String> getExtraDescription() {
        List<String> extraDescription = new ArrayList<>();
        extraDescription.addAll(HasRarity.super.getExtraDescription());
        extraDescription.addAll(getDisplayStats());
        return extraDescription;
    }

    @Override
    public Display getDisplay() {
        return textureDisplay;
    }

    @Override
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public Collection<Stat> getStats() {
        Collection<Stat> stats = this.stats.stream()
                .map(Stat::copy)
                .collect(Collectors.toSet());
        applyStatsBonus(stats);
        return stats;
    }

    @Override
    public Collection<Stat> getRawStats() {
        return Collections.unmodifiableCollection(this.stats);
    }

    @Override
    public int getAwakeningTimes() {
        return awakeningTimes;
    }

    @Override
    public void setAwakeningTimes(int awakeningTimes) {
        this.awakeningTimes = awakeningTimes;
    }

    @Override
    public double getBaseStatUpgradePercent() {
        return baseStatUpgradePercent;
    }

}
