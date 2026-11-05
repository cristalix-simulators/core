package dev.matswuuu.simulator.pet;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.awakening.Awakened;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.HasStats;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.*;
import java.util.stream.Collectors;

@Data
public class Pet implements IdentifiableGameObject, HasRarity, HasStats, Awakened {

    public static final String TYPE = "pet";
    public static final TypeRegistry<Pet> REGISTRY = new TypeRegistry<>(Pet.class, map -> {
        map.put(TYPE, Pet.class);
    });

    @SerializedName("id")
    private UUID id;
    @SerializedName("name")
    private String name;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("rawStats")
    private Set<Stat> rawStats = new LinkedHashSet<>();
    @SerializedName("modelDisplay")
    private ModelDisplay modelDisplay;
    @SerializedName("selected")
    private boolean selected;
    @SerializedName("locked")
    private boolean locked;
    @SerializedName("awakeningTimes")
    private int awakeningTimes;
    @SerializedName("baseStatUpgradePercent")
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
    public Rarity getRarity() {
        return rarity;
    }

    @Override
    public Collection<Stat> getStats() {
        Collection<Stat> stats = rawStats.stream()
                .map(Stat::copy)
                .collect(Collectors.toSet());
        applyStatsBonus(stats);
        return stats;
    }

    @Override
    public Collection<Stat> getRawStats() {
        return rawStats;
    }

    @Override
    public Display getDisplay() {
        return modelDisplay;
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
