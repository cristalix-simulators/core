package dev.matswuuu.simulator.stat;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.awakening.AwakeningService;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.aura.AuraFactory;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;
import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.game.pet.PetFactory;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.random.DoubleRange;
import dev.matswuuu.simulator.random.IntRange;
import dev.matswuuu.simulator.stat.config.FlatStatDefinition;
import dev.matswuuu.simulator.stat.config.StatConfig;
import dev.matswuuu.simulator.stat.range.FlatStatRange;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import org.junit.jupiter.api.BeforeAll;

import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins that stat enrichment and normalization actually reach the stats an object keeps.
 *
 * <p>{@code StatService#enrich(HasStats)} fills the config-derived fields of every {@link Stat} an
 * object owns ({@code displayName}, {@code textureDisplay}), and {@code StatRangeSet#normalize} clamps
 * its value. {@code Aura} and {@code Pet} serve their stats from {@code getStats()}, which hands back
 * defensive copies with the awakening bonus applied, so those copies are the only thing either call
 * can touch. Anything reading the stored stats afterwards - the persistence read path, which rebuilds
 * a stat from its persisted name and value alone - is therefore holding nulls, and
 * {@link Stat#getWithName()} renders a literal {@code "null"} in the tooltip.
 *
 * <p>The two normalization tests drive {@code AuraFactory}/{@code PetFactory} rather than reproducing
 * their body, because the factories are where the reachability bug lived. They also give the range and
 * the stat definition <em>different</em> display names: the factory runs normalize first and enrich
 * second, so if both had the same name a test could not tell which one actually supplied the value,
 * and the production wiring would still be untested.
 *
 * <p>No Bukkit is touched. {@code StatService} only needs a {@link ConfigSupplier}, and
 * {@code AwakeningService} only reads its config from {@code getBaseStatUpgradePercent}, so both are
 * constructed with the collaborators they do not use passed as null.
 */
class StatEnrichmentTest {

    private static final String STAT_NAME = "damage";
    /** The name {@code stat.yml} defines; {@code StatService#enrich} is what puts this on a stat. */
    private static final String STAT_DISPLAY_NAME = "Урон";
    /** A different name on the range, so a passing assertion proves {@code enrich} won. */
    private static final String RANGE_DISPLAY_NAME = "Урон (аура)";
    private static final double RANGE_MIN = 5;
    private static final double RANGE_MAX = 15;

    @BeforeAll
    static void registerGameObjectSubtypes() {
        // SimulatorModule populates GameObject.REGISTRY at bootstrap; the persistence round trip
        // resolves a document subtype through it, so a bare test has to do the same.
        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
    }

    @Test
    void enrichReachesAuraStats() {
        Aura aura = bareAura();
        statService().enrich(aura);

        Stat stat = singleStat(aura.getStats());
        assertEquals(STAT_DISPLAY_NAME, stat.getDisplayName(),
                "Aura stats must be enriched in place, not on the copies getStats() hands out");
        assertNotNull(stat.getTextureDisplay(),
                "An enriched stat carries the texture the stat config defines");
    }

    @Test
    void enrichReachesPetStats() {
        Pet pet = new Pet();
        pet.setName("wolf");
        pet.setStats(stats(10));

        statService().enrich(pet);

        Stat stat = singleStat(pet.getStats());
        assertEquals(STAT_DISPLAY_NAME, stat.getDisplayName(),
                "Pet stats must be enriched in place, not on the copies getStats() hands out");
        assertNotNull(stat.getTextureDisplay(),
                "An enriched stat carries the texture the stat config defines");
    }

    @Test
    void loadingAnAuraThenNormalizingRestoresItsStatDisplayData() {
        // The state a player owns after a restart: rebuilt from the persisted name and value, so the
        // display fields are absent until the load-time normalize puts them back.
        Aura loaded = GameObjectDocument.to(GameObjectDocument.from(bareAura()));
        assertNull(singleStat(loaded.getStats()).getDisplayName(),
                "The persisted stat carries only its name and value - that is the state under test");

        auraFactory().normalize(auraDefinition(), loaded);

        assertEquals(STAT_DISPLAY_NAME, singleStat(loaded.getStats()).getDisplayName(),
                "AuraFactory.normalize is the repair pass the load path relies on");
    }

    @Test
    void loadingAPetThenNormalizingRestoresItsStatDisplayData() {
        Pet loaded = GameObjectDocument.to(GameObjectDocument.from(barePet()));
        assertNull(singleStat(loaded.getStats()).getDisplayName(),
                "The persisted stat carries only its name and value - that is the state under test");

        petFactory().normalize(petDefinition(), loaded);

        assertEquals(STAT_DISPLAY_NAME, singleStat(loaded.getStats()).getDisplayName(),
                "PetFactory.normalize is the repair pass the load path relies on");
    }

    /**
         * Normalizing a loaded object clamps what it stored and refills the display data, so it has to
     * reach the stored stats. {@code StatService#normalize} does both, in that order, because
     * {@code StatRangeSet#normalize} also writes the display fields and {@code enrich} is what decides
     * them. See {@code StatService#normalize}.
     */
    @Test
    void normalizingClampsAStoredStatToTheDefinitionRange() {
        Aura loaded = GameObjectDocument.to(GameObjectDocument.from(bareAura()));
        // An out-of-range stored value - the shape a stat that has drifted in the config arrives in.
        loaded.getRawStats().forEach(stat -> stat.setValue(9999));

        auraFactory().normalize(auraDefinition(), loaded);

        assertEquals(RANGE_MAX, singleStat(loaded.getStats()).getValue(),
                "Normalizing must clamp an out-of-range stored value, not clamp a discarded copy");
    }

/**
     * The clamp is also the migration that repairs what the old persistence bug wrote. A base of 10
     * saved three times under the old code reads back as 10 * 1.5^(2*3) = 113.9, so this is the
     * value real players are holding on their first load after the fix, not a synthetic one.
     */
    @Test
    void normalizingRepairsAValueTheOldPersistenceBugCompounded() {
        Aura loaded = bareAura();
        loaded.setAwakeningTimes(6);
        loaded.getRawStats().forEach(stat -> stat.setValue(113.90625));
        assertEquals(113.90625, singleStat(loaded.getRawStats()).getValue(),
                "The fixture starts from the compounded value the old persistence produced");

        auraFactory().normalize(auraDefinition(), loaded);

        assertEquals(RANGE_MAX, singleStat(loaded.getRawStats()).getValue(),
                "A compounded stored value must be brought back inside the definition range");
    }

    @Test
    void normalizingRaisesAStoredValueBelowTheRange() {
        Aura loaded = bareAura();
        loaded.getRawStats().forEach(stat -> stat.setValue(-40));

        auraFactory().normalize(auraDefinition(), loaded);

        assertEquals(RANGE_MIN, singleStat(loaded.getRawStats()).getValue(),
                "The lower bound has to hold as well as the upper one");
    }

    /**
     * What is persisted is what the bonus is applied to, so saving an awakened object and reading it
     * back has to give the same answer however many times it is cycled. {@code AuraDocument#write}
     * persists {@code getRawStats()}; if it persisted {@code getStats()} instead, each cycle would fold
     * another {@code (1 + baseStatUpgradePercent)^awakeningTimes} into the stored value.
     *
     * <p>{@code baseStatUpgradePercent} is not persisted, so it has to be restored between cycles the
     * way {@code AuraFactory#normalize} does it on a real load - otherwise the multiplier is 0 after
     * the first cycle and the compounding stops after one step, which is what hides the bug.
     */
    @Test
    void savingAnAwakenedAuraDoesNotCompoundTheBonus() {
        Aura aura = bareAura();
        aura.setBaseStatUpgradePercent(0.5);
        aura.setAwakeningTimes(2);

        Aura reloaded = aura;
    for (int cycle = 0; cycle < 3; cycle++) {
            AuraDocument document = GameObjectDocument.from(reloaded);
            reloaded = GameObjectDocument.to(document);
            // What the load path does on a real join: the factory restores the configured multiplier.
            auraFactory().normalize(auraDefinition(), reloaded);
            reloaded.setAwakeningTimes(2);
            reloaded.setBaseStatUpgradePercent(0.5);
        }

        // The stored value is the base the bonus is applied to, so it must not move at all.
        assertEquals(10, singleStat(reloaded.getRawStats()).getValue(),
                "Persisting the derived stats bakes the awakening bonus into the stored value");
        // And the derived view stays put across cycles: 10 * 1.5^2. Compounding would reach 50.6.
        assertEquals(22.5, singleStat(reloaded.getStats()).getValue(),
                "The awakening bonus must be applied on read, not accumulated into the stored value");
    }

    private static Aura bareAura() {
        Aura aura = new Aura();
        aura.setName("fire_aura");
        aura.setStats(stats(10));
        return aura;
    }

    private static Pet barePet() {
        Pet pet = new Pet();
        pet.setName("wolf");
        pet.setStats(stats(10));
        return pet;
    }

    private static AuraFactory auraFactory() {
        return new AuraFactory(statService(), awakeningService());
    }

    private static PetFactory petFactory() {
        return new PetFactory(statService(), awakeningService());
    }

    private static AuraDefinition auraDefinition() {
        AuraDefinition definition = new AuraDefinition();
        definition.setName("fire_aura");
        definition.setDisplayName("Огненная аура");
        definition.setDescription("Описание");
        definition.setStats(statRangeSet());
        return definition;
    }

    private static PetDefinition petDefinition() {
        PetDefinition definition = new PetDefinition();
        definition.setName("wolf");
        definition.setDisplayName("Волк");
        definition.setDescription("Описание");
        definition.setStats(statRangeSet());
        return definition;
    }

    private static Set<Stat> stats(double value) {
        FlatStat stat = new FlatStat();
        stat.setName(STAT_NAME);
        stat.setValue(value);
        Set<Stat> stats = new LinkedHashSet<>();
        stats.add(stat);
        return stats;
    }

    private static Stat singleStat(Collection<Stat> stats) {
        assertEquals(1, stats.size(), "The fixture holds exactly one stat");
        return stats.iterator().next();
    }

    private static StatRangeSet statRangeSet() {
        FlatStatRange range = new FlatStatRange();
        range.setName(STAT_NAME);
        range.setDisplayName(RANGE_DISPLAY_NAME);
        range.setTextureDisplay(texture());
        range.setValue(new DoubleRange(RANGE_MIN, RANGE_MAX));

        StatRangeSet set = new StatRangeSet();
        set.setCount(new IntRange(1, 1));
        set.setStats(Set.of(range));
        return set;
    }

    private static StatService statService() {
        FlatStatDefinition definition = new FlatStatDefinition();
        definition.setName(STAT_NAME);
        definition.setDisplayName(STAT_DISPLAY_NAME);
        definition.setDescription("Урон");
        definition.setTextureDisplay(texture());

        StatConfig config = new StatConfig();
        config.setStats(Set.of(definition));
        config.setDefaultStats(Collections.emptySet());

        // The range set is registered the way SimulatorModule#registerStatConfig registers an aura
        // config, so the ranges hold the display data a normalization is expected to copy back.
        StatService statService = new StatService(stubSupplier(config));
        statService.registerEnrichingProvider(new EnrichingStatsProvider() {
            @Override
            public Collection<StatRangeSet> getStatRanges() {
                return Set.of(statRangeSet());
            }
        });
        return statService;
    }

    /** Only {@code getBaseStatUpgradePercent()} is called by the factories, and it reads the config. */
    private static AwakeningService awakeningService() {
        AwakeningConfig config = new AwakeningConfig();
        return new AwakeningService(null, null, stubAwakeningSupplier(config), null);
    }

    private static TextureDisplay texture() {
        TextureDisplay display = new TextureDisplay();
        display.setPath("textures/gui/stats/damage.png");
        display.setHash("abc123");
        return display;
    }

    private static ConfigSupplier<StatConfig> stubSupplier(StatConfig config) {
        return stub(() -> config);
    }

    private static ConfigSupplier<AwakeningConfig> stubAwakeningSupplier(AwakeningConfig config) {
        return stub(() -> config);
    }

    private static <T> ConfigSupplier<T> stub(java.util.function.Supplier<T> value) {
        return new ConfigSupplier<>() {
            @Override
            public T get() {
                return value.get();
            }

            @Override
            public void onReload(Consumer<T> oldConfig, Consumer<T> newConfig) {

            }
        };
    }

}