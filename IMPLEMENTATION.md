# Simulator Core — Implementation Guide

This document describes how the `simulator-core` framework is implemented
internally: its architecture decisions, lifecycle wiring, abstraction patterns,
and how the pieces fit together.  It uses the `alien-simulator` project as a
running concrete example of how a real simulator inherits from the framework.

---

## 1. Framework Architecture

### 1.1 The Three-Layer Split

`simulator-core` enforces a strict three-module architecture to prevent runtime
contamination between server APIs (Bukkit, Cristalix Core, Wada) and client
APIs (EngineX):

```
 ┌─────────────────────────────────────────────────────┐
 │                    commons (Java 8)                  │
 │  Domain interfaces, value objects, DTO payloads      │
 │  No Bukkit, no EngineX, no runtime dependencies      │
 └──────────┬──────────────────────────┬───────────────┘
            │                          │
            ▼                          ▼
 ┌──────────────────┐   ┌──────────────────────────┐
 │  plugin (Java 25) │   │      mod (Java 8)        │
 │  Server runtime   │   │  Client runtime          │
 │  Bukkit, Core,    │   │  EngineX, Wada client    │
 │  Wada, Mongo      │   │  UI screens, HUD, binds  │
 └──────────────────┘   └──────────────────────────┘
```

The dependency rule is enforced both by convention and by Java version
targeting:

- **`commons`** compiles at Java 8.  No dependency on `plugin` or `mod`.
- **`plugin`** compiles at Java 25.  Depends on `commons` — never imports
  EngineX classes.
- **`mod`** compiles at Java 8.  Depends on `commons` — never imports Bukkit
  or Cristalix Core server classes.

### 1.2 Feature Modules

Each game feature (aura, pet) mirrors the same three-way split:

```
feature:commons   — shared domain object (Java 8)
feature:plugin    — server config, factory, service, document, listeners (Java 25)
feature:mod       — client page, elements, local service (Java 8)
```

In `simulator-core` the aura and pet features live under `aura/` and `pet/`
directories, each with `commons`, `plugin`, `mod` sub-modules.  Their plugin
code currently lives inside the `plugin` module's `game/aura/` and `game/pet/`
packages, while their commons and mod code has dedicated modules.

### 1.3 Why This Exists

The framework exists because Cristalix server simulators share a large common
surface:

- Player lifecycle (data load, join, mod-loaded ready check)
- Collectible game objects (auras, pets) with rarity, stats, visuals
- Config loading from classpath + Git with profile overlays
- Client-server messaging and inventory UI
- Persistence to MongoDB
- Stat calculation, leaderboards, donate integration

Rather than each simulator re-implementing these, `simulator-core` provides
the base classes and wiring.  The concrete simulator (e.g. `alien-simulator`)
only implements its feature-specific domain logic.

---

## 2. Build System

### 2.1 Root Build

The root `build.gradle.kts` (`simulator-core/build.gradle.kts`) does three things:

1. **Lombok for all subprojects** via `compileOnly` / `annotationProcessor`
   against a version catalog entry — no subproject needs to declare Lombok.
2. **Publishing** — a `publishedModules` list controls which artifacts are
   published (commons, plugin, aura-commons, aura-mod, pet-commons, pet-mod).
3. **Maven repository** — private Cristalix repo at `repo.c7x.dev` with
   credentials resolved from env vars or `gradle.properties`.

```kotlin
// Root build pattern
subprojects {
    dependencies {
        compileOnly(rootProject.libs.lombok)
        annotationProcessor(rootProject.libs.lombok)
    }
}
```

### 2.2 Version Catalog

Dependencies are declared in a Gradle version catalog (`gradle/libs.versions.toml`):

- `config-core`, `config-bukkit`, `config-wada` — config framework
- `world`, `message.plugin`, `message.mod` — message transport
- `enginex` — client framework
- `diamondpaper` — Cristalix server API
- `tutorial.mod` — tutorial framework

### 2.3 Java Version Targeting

Each subproject sets its source/target compatibility:

```kotlin
// Java 8 (commons, mod, feature commons/mod)
java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

// Java 25 (plugin)
java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}
```

This version boundary is the compiler-enforced guarantee that server code
cannot use Java 25 features in client modules and vice versa.

### 2.4 How alien-simulator Uses It

`alien-simulator` is a separate Gradle project that depends on `simulator-core`
as a library.  Its `build.gradle.kts` uses the same version boundary patterns
and Lombok provisioning.  It has three modules: `commons`, `plugin`, `mod`.

```kotlin
// settings.gradle.kts (alien-simulator)
rootProject.name = "alien-simulator"
listOf("plugin", "mod", "commons")
    .filter { file(it).isDirectory }
    .forEach { include(it) }
```

The plugin module shades dependencies into a fat jar:

```kotlin
tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.get().map {
        if (it.isDirectory) it else zipTree(it)
    })
}
```

---

## 3. Lifecycle System

### 3.1 Server Boot Sequence

**`SimulatorPlugin`** (`plugin/.../SimulatorPlugin.java`) is the Bukkit plugin
entry point:

```java
public abstract class SimulatorPlugin extends JavaPlugin {
    public static final String PROFILE = System.getenv().getOrDefault("PROFILE", "dev");
    private final Set<AppModule> modules = new HashSet<>();

    public abstract void init();

    public <T extends AppModule> T registerModule(T module) {
        modules.add(module);
        module.init();
        return module;
    }

    @Override
    public final void onLoad() {
        // 1. Disable time updates (MinecraftServer.DISABLE_TIME_UPDATE = true)
        // 2. Set chunk light to 15 (FixedChunkLight)
        // 3. Set spawn-protection=0, allow-flight=true
    }

    @Override
    public final void onEnable() {
        init();  // abstract — concrete plugin creates its modules here
    }

    @Override
    public final void onDisable() {
        modules.forEach(AppModule::destroy);
    }
}
```

Key design decisions:

- `onLoad()` applies global Minecraft server tuning that must happen at load
  time (before worlds are created).
- `onEnable()` is final in the framework — the concrete plugin only implements
  `init()`, which creates and registers `AppModule` instances.
- Module `init()` is called immediately on registration, giving each module a
  chance to wire its own dependencies incrementally.
- Destruction happens in reverse registration order (via the insertion-ordered
  `Set`).

### 3.2 AppModule

**`AppModule`** (`plugin/.../AppModule.java`) is the simplest lifecycle
contract:

```java
public interface AppModule {
    default void init() {}
    default void destroy() {}
}
```

The framework defines several `AppModule` implementations that bootstrap the
runtime in a fixed order:

1. **`ObjectMapperModule`** — configures Jackson with the custom Cristalix
   ObjectMapper builder.
2. **`ConfigModule`** — sets up configuration providers and registers all
   config keys.
3. **`MongoModule`** — connects to MongoDB via Core's `IPlayerDataService`.
4. **`WadaModule`** — initializes the Wada mod loader.
5. **`SimulatorModule`** — the composition root that creates every service,
   registers factories and listeners and commands.

### 3.3 SimulatorModule

**`SimulatorModule<T extends ConfigModule>`** (`plugin/.../SimulatorModule.java`)
is the heart of server-side wiring.  It is abstract — every concrete simulator
must subclass it.

Constructor:

```java
public SimulatorModule(Plugin plugin, ObjectMapper objectMapper, T configModule) {
    this.executor = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());
    // ... stores plugin, objectMapper, configModule
}
```

Abstract methods (inheritor must implement):

```java
protected abstract SimulatorPlayerFactory<?> getPlayerFactory();
protected abstract SimulatorPlayerInitializer<?> getPlayerInitializer();
protected abstract SimulatorPlayerService<?> getPlayerService();
protected abstract void registerBeans();
```

Override hooks (optional, always call super):

```java
protected void registerEventListeners(PluginManager pluginManager)  // Bukkit events
protected void registerMessageListeners(MessageService messageService)  // payload handlers
protected void registerCommands(IBukkitCommanderService commanderService)  // commands
```

The `init()` method (called by `SimulatorPlugin.registerModule()`) runs this
sequence:

1. **Register GameObject subtypes** in the global `GameObject.REGISTRY` and
   `GameObjectDocument.REGISTRY` (GameResource, Aura, Pet).
2. **Register Core API services** — `IMapService`, `IInvoiceService`,
   `ICouponsService`.
3. **Create infrastructure services** — `MessageService`, `SimulatorWorldService`,
   `FakeMiningService`, Wada config init.
4. **Create the player service** — calls `getPlayerService()`.
5. **Create domain services** — `ResourcePackService`, `PermissionService`,
   `DonateService`, `LeaderboardService`, `StatService`, `GameObjectService`,
   `ResourceService`, `AuraService`, `PetService`, `LootBoxService`,
   `RebirthService`, `VisualObjectService`, `MenuService`, `NotificationService`,
   `SettingsService`, `PlayerStatisticsService`.
6. **Register configs and factories** with `GameObjectService`.
7. **Create server-side menus** — `InventoryMenu`, `LootBoxMenu`, `RebirthMenu`.
8. **Start scheduled tasks** — leaderboard updates every minute, HUD updater
   every second, fake mining tick, playtime counter.
9. **Call `registerBeans()`** — the inheritor's hook to register its own
   objects and wire features.
10. **Create the player factory and initializer** — `getPlayerFactory()`,
    `getPlayerInitializer()`.
11. **Init realm status** to `WAITING_FOR_PLAYERS`.
12. **Register all listeners and commands** via the override hooks.

### 3.4 ConfigModule

**`ConfigModule`** (`plugin/.../config/ConfigModule.java`) is itself an
`AppModule` with its own `init()`:

1. Create `ConfigurationService` with Jackson + default format registry.
2. Register `ClasspathConfigProvider` — reads config files from the classpath
   `config/` directory.
3. Register `GitConfigProvider` — reads from a Git repository (URL from
   `CONFIG_GIT_URL` env var), overriding classpath values.
4. Apply profiles from `SimulatorPlugin.PROFILE`.
5. Call `registerConfigs()` — abstract, overridden by inheritors to register
   their own config keys.
6. `configService.reload()` — initial load of all configs.

All built-in configs are registered in the base `registerConfigs()`:

```
core.realm, simulator.database.mongo, simulator.permission,
simulator.player, simulator.donate, simulator.leaderboard,
simulator.world, simulator.resourcePack, simulator.lootBox,
simulator.stat, simulator.resource, simulator.aura, simulator.pet,
simulator.rebirth, plus Wada config modules
```

Feature modules extend this:

```java
// AlienConfigModule
public class AlienConfigModule extends ConfigModule {
    // ...
    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);  // all built-in configs
        this.eggConfig = service.registerConfig(GameEggConfig.class, "simulator.egg");
        this.alienConfig = service.registerConfig(AlienConfig.class, "simulator.alien");
        this.shopConfig = service.registerConfig(ShopConfig.class, "simulator.shop");
        this.oreConfig = service.registerConfig(OreConfig.class, "simulator.ore");
        // ...
    }
}
```

### 3.5 Client Boot Sequence

**`SimulatorMod`** (`mod/.../SimulatorMod.java`) extends `JavaMod`:

```java
public abstract class SimulatorMod extends JavaMod {
    private static SimulatorMod INSTANCE;
    private final Map<Class<?>, Bean> beans = new HashMap<>();
    public abstract String getBindCategory();
}
```

**`onLoad()`** (synchronous, main thread):

1. Sets `INSTANCE = this` (singleton pattern).
2. Registers `this::destroyBeans` as the destroy callback.
3. Calls `registerBinds()` — subclasses define their `KeyBind` static fields
   here.  Built-in binds: E=Inventory, Q=Location menu, H=Rebirth menu.

**`asyncOnLoad()`** (off-thread, after resources loaded):

1. Registers deserializers for all `TypeRegistry`-based types: `Stat`,
   `StatRange`, `Display`, `ItemDisplay`, `GameObject`, `LootBoxOption`.
2. Calls `registerBeans()` — subclasses register their `Bean` instances.
3. Calls `initBeans()` — iterates all beans calling `init()`.
4. Calls `init()` — subclass extension point.
5. Reloads textures (`SimulatorTexture.reload()`).
6. Sends `"sim:mod-loaded"` message to the server via `ModTransfer`, which
   unblocks the server's deferred message queue.

**`Bean`** (`mod/.../Bean.java`):

```java
public interface Bean {
    default void init() {}
    default void destroy() {}
}
```

Beans are the client analogue of `AppModule`.  Framework beans registered by
`SimulatorMod.registerBeans()`: `TutorialService`, `VisualObjectService`,
`HudService`, `NotificationService`, `InventoryMenuManager`,
`LootBoxMenuManager`, `RebirthMenuManager`.

The `AlienSimulatorMod` adds its own beans:

```java
@Override
protected void registerBeans() {
    super.registerBeans();
    registerBean(new PetService());
    registerBean(new ShopMenuManager());
    registerBean(new DonateButtonManager());
    registerBean(new WorldTextManager());
    registerBean(new TutorialButtonManager());
    registerBean(new IncubatorSlotManager());
    registerBean(new OreRecyclerBarManager());
    // ...
}
```

### 3.6 Lifecycle as Implemented by alien-simulator

```
AlienSimulatorPlugin.init()
├── ObjectMapperModule        → configures Jackson subtypes
├── AlienConfigModule         → registers built-in + alien configs
├── MongoModule               → connects MongoDB
├── WadaModule                → inits Wada
└── AlienSimulatorModule      → wires all services
    ├── registerBeans()       → registers GameObjects, factories, services, HUD
    ├── registerEventListeners()
    ├── registerMessageListeners()
    └── registerCommands()

AlienSimulatorMod.onLoad()
└── registerBinds()

AlienSimulatorMod.asyncOnLoad()
├── registerBeans()           → client managers, visual types, inventory pages
├── initBeans()
├── init()                    → builds InventoryMenu pages, HUD layout
└── sends "sim:mod-loaded"
```

---

## 4. Configuration System

### 4.1 ConfigSupplier<T>

**`ConfigSupplier<T>`** (from the `dev.matswuuu.config` library) is the
central configuration primitive.  It wraps a `T` and supports reload
callbacks:

```java
public class ConfigSupplier<T> {
    public T get();
    public void onReload(Consumer<T> oldConfig, Consumer<T> newConfig);
}
```

Config values are never cached directly in service code.  Instead, services
either call `configSupplier.get()` each time they need the value, or register
`onReload` callbacks to rebuild derived state:

```java
// GameObjectService registers onReload to rebuild definition cache
config.onReload(
    oldConfig -> removeDefinitions(oldConfig.getDefinitions()),
    newConfig -> cacheDefinitions(newConfig.getDefinitions())
);
```

### 4.2 ConfigurationService

`ConfigurationService` is the registry and loader:

- Providers can be chained (classpath first, then Git overlay).
- Profiles select which variant of a config file to load (e.g., `dev` vs `prod`).
- All configs are reloaded atomically via `service.reload()`.

### 4.3 Config Key Convention

Config keys follow a dot-separated convention matching the YAML file paths:

```
simulator.alien       → config/simulator.alien.yml
simulator.egg         → config/simulator.egg.yml
simulator.ore         → config/simulator.ore.yml
```

Each config key maps to a single config class with `@Data` and validation
annotations:

```yaml
# config/simulator.alien.yml
maxTier: 5
maxEvolutionsByRarity:
  COMMON: 3
  RARE: 5
aliens:
  - name: "zorg"
    displayName: "Зорг"
    rarity: COMMON
    productionAmount: "10"
    modelDisplay:
      path: "models/aliens/zorg.json"
      texturePath: "textures/aliens/zorg.png"
      animation: "idle"
    stats:
      count:
        min: 1
        max: 2
      stats:
        - type: flat
          name: "production-amount"
          value: { min: 1, max: 5 }
          minValue: 0
          maxValue: 100
```

> `name` references a stat registered in `simulator.stat`; its `displayName` and
> optional `textDisplay` are resolved from there server-side, so ranges no
> longer repeat them.


### 4.4 How It Wires in ConfigModule

`ConfigModule` owns all `ConfigSupplier` fields and exposes them via `@Getter`.
The subclass (`AlienConfigModule`) adds its own:

```java
@Getter
public class AlienConfigModule extends ConfigModule {
    private ConfigSupplier<AlienConfig> alienConfig;
    // ...

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);  // registers all framework configs
        this.alienConfig = service.registerConfig(AlienConfig.class, "simulator.alien");
        // ...
    }
}
```

The `AlienSimulatorModule` then accesses configs:

```java
ConfigSupplier<AlienConfig> alienConfig = configModule.getAlienConfig();
// Either call .get() for current value, or .onReload() for reload notification
```

---

## 5. Game Object System

The game object system is the framework's abstraction for collectible/equippable
items.  It standardizes the lifecycle from configuration definition at startup
through runtime object creation to client display.

### 5.1 Type Registries

**`TypeRegistry<T>`** (`commons/.../TypeRegistry.java`) maps string type names
to concrete classes.  It is used for polymorphic serialization (Jackson's
`@JsonTypeInfo` analogue) and runtime type lookup.

```java
TypeRegistry<GameObject> REGISTRY = new TypeRegistry<>(GameObject.class);
REGISTRY.registerSubtype("aura", Aura.class);
REGISTRY.registerSubtype("pet", Pet.class);
REGISTRY.registerSubtype("alien", Alien.class);

// Lookup
String typeName = REGISTRY.getSubtype(alien.getClass());   // "alien"
Class<?> clazz = REGISTRY.getSubclass("alien");             // Alien.class
```

Each polymorphic hierarchy has its own registry: `GameObject.REGISTRY`,
`GameObjectDocument.REGISTRY`, `Stat.REGISTRY`, `Display.REGISTRY`.

### 5.2 GameObject

**`GameObject`** (`commons/.../game/GameObject.java`) is the base interface
for all client-visible collectible objects:

```java
public interface GameObject {
    TypeRegistry<GameObject> REGISTRY = new TypeRegistry<>(GameObject.class);
    String getName();              // unique config key
    String getDisplayName();       // visible name on client
    String getDescription();       // description text
    default List<String> getExtraDescription() { return List.of(); }
    default Display getDisplay() { return null; }
}
```

**`IdentifiableGameObject`** extends `GameObject` with `UUID getId()`.  Used
for items that can have multiple instances (auras, pets, aliens, eggs).

### 5.3 GameObjectDefinition

**`GameObjectDefinition<T>`** (`plugin/.../game/GameObjectDefinition.java`)
is the config blueprint.  It holds the values that come from YAML config files:

```java
// AlienDefinition
@Getter
public class AlienDefinition implements GameObjectDefinition<Alien>, HasRarityDefinition {
    private String name;
    private String displayName;
    private ModelDisplay modelDisplay;
    private Rarity rarity;
    private BigNumber productionAmount;
    private StatRangeSet stats;
}
```

### 5.4 GameObjectConfig

**`GameObjectConfig`** (`plugin/.../game/GameObjectConfig.java`) is a config
root that exposes a collection of definitions:

```java
// AlienConfig
public class AlienConfig implements GameObjectConfig {
    private int maxTier;
    private Map<Rarity, Integer> maxEvolutionsByRarity;
    private Set<AlienDefinition> aliens;
    private Set<AlienEvolutionDefinition> evolutions;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        List<GameObjectDefinition<?>> defs = new ArrayList<>();
        defs.addAll(aliens);
        defs.addAll(evolutions);
        return defs;
    }
}
```

### 5.5 GameObjectFactory

**`GameObjectFactory<P, T>`** (`plugin/.../game/GameObjectFactory.java`)
is the bridge from definition to runtime object:

```java
public interface GameObjectFactory<P, T extends GameObject> {
    Class<?> getDefinitionType();
    T create(P definition);
    void normalize(P definition, T object);
}
```

- `getDefinitionType()` returns the definition class this factory handles.
- `create(definition)` builds a new runtime object with a random UUID and
  randomized stats (via `StatRangeSet.random()`).
- `normalize(definition, object)` refreshes display fields (display name,
  description, rarity, model path, texture URL) from the definition.  This is
  called both at creation time and on config reload.

Concrete example — **`AlienFactory`**:

```java
public class AlienFactory implements GameObjectFactory<AlienDefinition, Alien> {
    private final GameObjectService gameObjectService;

    @Override
    public Alien create(AlienDefinition definition) {
        Alien alien = new Alien();
        alien.setId(UUID.randomUUID());
        alien.setName(definition.getName());
        alien.setStats(definition.getStats().random());          // randomize
        alien.setEvolutions(new HashSet<>());
        normalize(definition, alien);                            // resolve display fields
        return alien;
    }

    @Override
    public void normalize(AlienDefinition definition, Alien alien) {
        if (definition.supports(alien)) {
            alien.setDisplayName(definition.getDisplayName());
            alien.setModelDisplay(definition.getModelDisplay());
            alien.setRarity(definition.getRarity());
            alien.setProductionAmount(definition.getProductionAmount());
            gameObjectService.normalize(alien.getEvolutions());  // normalize sub-objects!
            definition.getStats().normalize(alien.getStats());    // clamp to bounds
        }
    }
}
```

### 5.6 GameObjectService

**`GameObjectService`** (`plugin/.../game/GameObjectService.java`) is the
central registry:

```java
public class GameObjectService {
    private final Map<Class<?>, GameObjectFactory<?, ?>> factories = new HashMap<>();
    private final Map<String, GameObjectDefinition<?>> allDefinitions = new HashMap<>();
}
```

Key operations:

- `registerConfig(ConfigSupplier<? extends GameObjectConfig>)` — caches all
  definitions by name, registers `onReload` to evict old and cache new.
- `registerFactory(factory)` — indexes factory by its definition type class.
- `getFactory(properties)` — finds factory by definition class match.
- `create(definition)` or `create(name)` — creates a runtime object.
- `normalize(object)`, `normalize(collection)` — refreshes display fields.
- `requireDefinition(name)` / `getDefinition(name)` — definition lookup.
- `getAllDefinitions(class)` — iterates definitions of a given type.

### 5.7 Full Object Lifecycle

```
Config YAML file
      │
      ▼
GameObjectConfig (e.g. AlienConfig)
  └── Set<Definition> (e.g. Set<AlienDefinition>)
      │
      │  via GameObjectService.registerConfig()
      ▼
GameObjectService.allDefinitions indexed by name
      │
      │  via GameObjectService.create("zorg")
      ▼
GameObjectFactory<AlienDefinition, Alien>.create(definition)
  ├── new Alien()
  ├── UUID.randomUUID()
  ├── definition.getStats().random()     ← random stat values from ranges
  └── normalize(definition, alien)
      ├── copy displayName, description, rarity
      ├── resolve model/texture references
      └── normalize sub-objects (evolutions)
      │
      ▼
Alien instance stored in SimulatorPlayer.inventory
      │
      │  on client request
      ▼
Alien.toDocument() → GameObjectDocument (polymorphic JSON) → MongoDB
```

The normalize step is called again on config reload via `onReload` to update
all in-memory objects with the latest display/balance values without
regenerating their identity or stats.

---

## 6. Player Model

### 6.1 SimulatorPlayer

**`SimulatorPlayer`** (`plugin/.../player/SimulatorPlayer.java`) is the
in-memory server-side player.  It is abstract — the concrete simulator adds
its own domain fields.

Framework fields:

| Field | Type | Purpose |
|-------|------|---------|
| `id` | `UUID` | Crystal UUID |
| `inventory` | `SimulatorPlayerInventory` | Item collection |
| `purchasedDonate` | `Map<String, Integer>` | Donate product purchases |
| `statistics` | `Map<String, BigNumber>` | Persistent statistics |
| `rebirth` | `int` | Rebirth count |
| `rebirthPoints` | `int` | Points spent on upgrades |
| `resources` | `Map<String, GameResource>` | Currency/resources |
| `activeAuraId` | `UUID` | Selected aura |
| `activePetIds` | `Set<UUID>` | Active pets |
| `lootBoxStore` | `PlayerLootBoxStore` | Loot box state |
| `settings` | `SimulatorPlayerSettings` | Player preferences |
| `stats` | `Map<String, Stat>` | Base stats |
| `statProviders` | `Set<StatProvider>` | Active contributions |

Abstract methods:

```java
public abstract SimulatorPlayerInventory createInventory();
public abstract SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument();
```

The constructor wires two stat providers automatically — one from the active
aura, one from active pets:

```java
protected SimulatorPlayer(UUID id) {
    this.id = id;
    this.inventory = createInventory();
    registerStatProvider(() -> {
        Aura aura = getActiveAura().orElse(null);
        return aura == null ? Set.of() : aura.getStats();
    });
    registerStatProvider(() ->
        getActivePets().stream()
            .flatMap(pet -> pet.getStats().stream())
            .toList()
    );
}
```

### 6.2 AlienSimulatorPlayer

`AlienSimulatorPlayer` extends `SimulatorPlayer` with alien-specific state:

```java
public class AlienSimulatorPlayer extends SimulatorPlayer {
    private Map<Integer, IncubatorSlot> incubatorSlots;   // slot ID → slot
    private Map<String, AutoGrower> autoGrowers;          // world ID → grower
    private Map<String, Map<Long, Ore>> ores;             // world → blockKey → ore
    private OrePickaxe pickaxe;
    private OreRecycler oreRecycler;
    private ServerUfo ufo;
}
```

### 6.3 Player Factory / Initializer / Service Triad

The player lifecycle is split across three abstract classes:

**`SimulatorPlayerFactory<T>`** — creates empty player instances:

```java
public abstract class SimulatorPlayerFactory<T extends SimulatorPlayer> {
    public abstract Class<? extends SimulatorPlayerDocument<T>> getDocumentClass();
    public abstract T createPlayer(UUID playerId);
    public void initializeNewPlayer(T simulatorPlayer) { }  // override for first-join setup
}
```

**`SimulatorPlayerInitializer<T>`** — three-phase initialization.  The phases
are called at different points in the player join sequence:

```java
public abstract class SimulatorPlayerInitializer<T extends SimulatorPlayer> {
    // Phase 1: after data load, before player spawns
    public void initializeData(T simulatorPlayer) {
        // inventory limits, base stats, initial resources, normalize game objects
    }

    // Phase 2: after join, before world is ready
    public void initializePlayer(T simulatorPlayer) {
        // health, food, gamemode, teleport to start world, resource pack
    }

    // Phase 3: after mod signals readiness
    public void initializeMods(T simulatorPlayer) {
        // visual objects, settings sync
    }
}
```

`AlienSimulatorPlayerInitializer` adds alien-specific init:

```java
@Override
public void initializeData(AlienSimulatorPlayer player) {
    super.initializeData(player);
    if (player.getPickaxe() != null) gameObjectService.normalize(player.getPickaxe());
    if (player.getUfo() != null) gameObjectService.normalize(player.getUfo());
    incubatorService.initializeInitialSlots(player);
    incubatorService.normalizeSlots(player.getIncubatorSlots().values());
    autoGrowerService.initializeAutoGrowers(player);
    oreService.initializeOres(player);
}

@Override
public void initializePlayer(AlienSimulatorPlayer player) {
    super.initializePlayer(player);
    incubatorService.initializeSlots(player, player.getIncubatorSlots().values());
}
```

**`SimulatorPlayerService<T>`** — inventory operations:

```java
public abstract class SimulatorPlayerService<T extends SimulatorPlayer> {
    protected final ConfigSupplier<PlayerConfig> playerConfig;

    public abstract void initializeInventory(T player);  // sets limits from config
    public abstract AddResult addItem(T player, GameObject item);
    public abstract void removeItem(T player, GameObject item);
    public abstract void removeItems(T player, Collection<GameObject> items);
}
```

### 6.4 Player Data Flow

```
Player joins
      │
      ▼
PlayerDataLoadEventListener (Bukkit listener)
  ├── IPlayerDataService.loadData(playerId) → JSON
  ├── Find document class via playerFactory.getDocumentClass()
  ├── ObjectMapper.readValue(json, documentClass)
  ├── document.read() → SimulatorPlayer instance
  │   ├── createPlayer(id)            ← factory
  │   ├── populate inventory from docs
  │   ├── populate resources, stats, settings
  │   └── restore active aura/pet IDs from selected flags
  ├── player.setBungeePlayer(simulatorPlayer)
  └── playerInitializer.initializeData(simulatorPlayer)
      │
      ▼ (async: PlayerJoinEvent)
PlayerJoinEventListener
  └── playerInitializer.initializePlayer(simulatorPlayer)
      │
      ▼ (async: "sim:mod-loaded" message received)
ModLoadedEventListener
  └── playerInitializer.initializeMods(simulatorPlayer)
```

### 6.5 Inventory

**`SimulatorPlayerInventory`** (`plugin/.../player/SimulatorPlayerInventory.java`)
uses a `Multimap<String, GameObject>` keyed by section name.  Sections are
determined by type routing — `getSection(GameObject)` maps types to groups:

```java
// Base routing
public String getSection(String itemType) {
    return switch (itemType) {
        case Aura.TYPE -> Aura.TYPE;    // "aura" → "aura" section
        case Pet.TYPE -> Pet.TYPE;      // "pet" → "pet" section
        default -> OTHER;               // "other" section
    };
}
```

`AlienPlayerInventory` overrides this to add an alien section:

```java
public class AlienPlayerInventory extends SimulatorPlayerInventory {
    @Override
    public String getSection(GameObject gameObject) {
        return switch (gameObject) {
            case Alien _ -> "alien";
            default -> super.getSection(gameObject);
        };
    }
}
```

Each section has a configurable limit.  `addItem()` checks the limit and
returns `SUCCESS` or `LIMIT_REACHED`.

---

## 7. Stat System

### 7.1 Stat Hierarchy

**`Stat`** (`commons/.../stat/Stat.java`) is an abstract class:

```java
public abstract class Stat implements Comparable<Stat> {
    public static final TypeRegistry<Stat> REGISTRY = new TypeRegistry<>(Stat.class, map -> {
        map.put(FlatStat.TYPE, FlatStat.class);
        map.put(PercentStat.TYPE, PercentStat.class);
    });

    private String name;
    private String displayName;

    public abstract double getValue();
    public abstract String getDisplayValue();
    public abstract void merge(Stat other);
    public abstract Stat copy();
    public boolean canMerge(Stat other) {
        if (getClass() != other.getClass()) return false;
        return other.getName().equals(getName());
    }
}
```

**`FlatStat`** — simple additive value with min/max bounds:

```java
public class FlatStat extends Stat {
    public static final String TYPE = "flat";
    private double value, minValue, maxValue;
    // merge: average, copy: new instance
}
```

**`PercentStat`** — percentage stored as a fraction (0.05 = 5%):

```java
public class PercentStat extends Stat {
    public static final String TYPE = "percent";
    private double value;
    // getDisplayValue: "5%"
}
```

### 7.2 StatRange Hierarchy

At config time, stats are defined as ranges rather than fixed values.
**`StatRange`** is the config-time analogue of `Stat`:

```java
public abstract class StatRange<T extends Stat> {
    public abstract T random();           // pick a random value within range
    public abstract void normalize(T stat);  // clamp to bounds
    public abstract boolean supports(Stat stat);
}
```

- **`FlatStatRange`**: wraps a `DoubleRange value`, `DoubleRange minValue`,
  `DoubleRange maxValue`.
- **`PercentStatRange`**: wraps a `DoubleRange value`.
- **`StatRangeSet`**: wraps an `IntRange count` and a `Set<StatRange<?>>`.
  `random()` picks `count` random stat ranges from the set, generates random
  values for each, and returns the set.

```java
StatRangeSet rangeSet = definition.getStats();
Set<Stat> randomStats = rangeSet.random();  // e.g. 2-3 random stats
rangeSet.normalize(randomStats);            // clamp values to bounds
```

### 7.3 StatHolder & StatProvider

**`StatHolder`** (`commons/.../stat/StatHolder.java`) is the aggregation
interface.  It is implemented by `SimulatorPlayer`:

```java
public interface StatHolder {
    void registerStat(Stat stat);                     // register a base stat
    void registerStatProvider(StatProvider provider); // register a contribution source
    BigNumber getStatValue(String statName);          // compute total value
    BigNumber calculate(BigNumber base, String statName); // apply stat as multiplier
}
```

**`StatProvider`** is a `@FunctionalInterface`:

```java
@FunctionalInterface
public interface StatProvider {
    Collection<Stat> getStats();
}
```

### 7.4 Stat Value Computation

`SimulatorPlayer.getStatValue()` implements full aggregation with caching:

```java
public BigNumber getStatValue(String statName) {
    BigNumber cached = statValueCache.get(statName);
    if (cached != null) return cached;

    Stat baseStat = stats.get(statName);
    double result = baseStat.getValue();

    // Merge from all providers (active aura, active pets, etc.)
    for (StatProvider provider : statProviders) {
        for (Stat providerStat : provider.getStats()) {
            if (baseStat.canMerge(providerStat)) {
                result += providerStat.getValue();
            }
        }
    }

    BigNumber value = new BigNumber(result);
    statValueCache.put(statName, value);
    return value;
}
```

The cache is invalidated when auras or pets change:

- `setActiveAura(aura)` or `setActivePetIds(petIds)` → `invalidateStatCache()`
- `PetService.deactivatePet()` → `invalidateStatCache()`

### 7.5 Concrete Usage in alien-simulator

Alien stat names are defined as constants:

```java
@UtilityClass
public class AlienStat {
    public final String PRODUCTION_AMOUNT = "production-amount";
    public final String DOUBLE_CHANCE = "double-chance";
    public final String LUCK = "luck";
    public final String INCOME_MULTIPLIER = "income-multiplier";
    public final String SELL_PRICE = "sell-price";
}
```

`AlienService.produceResources()` uses `calculate()` to apply the stat as a
multiplier:

```java
private void produceResources(AlienSimulatorPlayer player, Alien alien) {
    BigNumber amount = player.calculate(
        alien.getProductionAmount(),
        AlienStat.PRODUCTION_AMOUNT
    );
    boolean doubleAmount = player.getStatValue(AlienStat.DOUBLE_CHANCE)
            .lessThan(ThreadLocalRandom.current().nextDouble());
    if (doubleAmount) amount.multiply(2);
    player.addResource("ethereum", amount);
}
```

---

## 8. Rarity & Visual Display

### 8.1 Rarity

**`Rarity`** (`commons/.../rare/Rarity.java`) is an enum:

```java
public enum Rarity {
    COMMON("§7", "Обычная"),
    RARE("¨2a65bd", "Редкая"),
    EPIC("¨7e4aec", "Эпическая"),
    LEGENDARY("¨ffc942", "Легендарная"),
    MYTHIC("¨e73d4b", "Мифическая"),
    SECRET("¨8cb8ff", "Секретная");

    public String getColoredDisplayName() {
        return getTextColor() + getDisplayName();
    }
}
```

`HasRarity` provides default `getExtraDescription()` that appends the colored
rarity name to the tooltip.  `HasRarityDefinition` is the config-time variant.

On the client, `HasRarityElement` maps rarity to outline gradient colors shown
on `SelectableItemElement` buttons.

### 8.2 Display Types

**`Display`** (`commons/.../visual/display/Display.java`) is a marker
interface with its own `TypeRegistry`:

```java
public interface Display {
    TypeRegistry<Display> REGISTRY = new TypeRegistry<>(Display.class);
}
```

**`TextureDisplay`** — 2D texture (used by auras, items):

```java
public class TextureDisplay implements Display {
    private String path;   // URL
    private String hash;   // resource pack hash
}
```

**`ModelDisplay`** — 3D model (used by pets, aliens):

```java
public class ModelDisplay implements Display {
    private String path;          // model file path
    private String texturePath;   // texture file path
    private String animation = "idle";
    private float scale = 1;
    private double baseSize = 16;
    private double[] pos;         // position offset
    private double[] rotation;    // rotation
}
```

**`ItemDisplay`** — Bukkit item-based display (interface).

`GameObject.getDisplay()` returns one of these.  The client's `CompoundDisplay`
reads it and renders the appropriate visual.

### 8.3 Display Normalization (Server Side)

When a factory normalizes an object, it resolves external references.  For
auroids, the `AuraFactory` resolves `AuraTexture` through Wada's registry:

```java
AuraTextureDisplay configDisplay = definition.getTextureDisplay();
AuraTexture auraTexture = Optional.ofNullable(
    AuraTexture.getByName(configDisplay.getName())
).orElseGet(() -> new AuraTexture(configDisplay.getPath(), configDisplay.getHash()));

TextureDisplay resolved = new TextureDisplay();
resolved.setPath(auraTexture.getUrl());
resolved.setHash(auraTexture.getHash());
aura.setTextureDisplay(resolved);
```

For `AlienFactory`, the model display is copied directly from the definition
(since model paths are already resolved URLs):

```java
alien.setModelDisplay(definition.getModelDisplay());
```

---

## 9. Client↔Server Messaging

### 9.1 Transport Layer

Messaging is built on Cristalix's `MessageService` (`dev.matswuuu.message`).
It wraps the socket-based transport and provides typed JSON serialization.

- **Server**: `MessageServiceImpl` created in `SimulatorModule.init()`.
- **Client**: `MessageService.get()` static accessor.

### 9.2 Payload DTO Convention

All payload DTO classes live in `commons` so both sides see the same types.
They follow a strict Lombok pattern:

```java
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenPlayerInventoryPayload {
    private UUID playerId;
    private String playerName;
    private String skinTextures;
}
```

The `@NoArgsConstructor` is required for Jackson deserialization.  Fields with
polymorphic types use `TypeRegistry` + Jackson `@JsonTypeInfo`.

### 9.3 Server Listener Pattern

Server-side message handlers implement `PayloadListener<T>`:

```java
public class InteractIncubatorSlotPayloadListener
        implements PayloadListener<InteractIncubatorSlotPayload> {

    private final IncubatorSlotMenu incubatorSlotMenu;

    @Handler
    public void handle(MessageContext context, InteractIncubatorSlotPayload payload) {
        incubatorSlotMenu.open(payload.getPlayerId(), payload.getSlotId());
    }
}
```

Registered in `registerMessageListeners()`:

```java
messageService.registerListener(new InteractIncubatorSlotPayloadListener(incubatorSlotMenu));
```

### 9.4 Client Request Pattern

Client-side requests use `sendAndAwait()`:

```java
MessageService.get().sendAndAwait(
    "sim:inv-items-req",
    new RequestLoadItemsPayload(playerId, pageId, offset),
    "sim:inv-items-res",
    RequestLoadItemsPayload.class
).whenComplete((response, throwable) -> {
    if (throwable != null) { /* error */ }
    // use response.getItems(), response.getCount(), etc.
});
```

The client sends on one channel (`sim:inv-items-req`) and awaits a response on
another (`sim:inv-items-res`).  The `MessageService` matches request to
response by correlation ID.

### 9.5 Deferred Message Queue

Messages sent from the server before the client mod loads must be deferred.
The framework handles this with `DeferredMessageHandler`:

```java
DeferredMessageHandler handler = new DeferredMessageHandler(plugin, "sim:mod-loaded");
handler.addQueueInfo(new QueueInfo("sim", Set.of("simulator-mod"), QueueInfo.Action.PASS));
pluginManager.registerEvents(handler, plugin);
```

When the client sends `"sim:mod-loaded"`, the handler delivers all queued
messages.  Until then, messages on `sim:*` channels are buffered.

### 9.6 Channel Reference

All channels implemented in the framework and by alien-simulator:

| Channel | Direction | Payload | Purpose |
|---------|-----------|---------|---------|
| `sim:mod-loaded` | C→S | (string) | Client ready signal |
| `sim:open-inv` | S→C | `OpenPlayerInventoryPayload` | Open inventory menu |
| `sim:inv-items-req` | C→S | `RequestLoadItemsPayload` | Request page items |
| `sim:inv-items-res` | S→C | `RequestLoadItemsPayload` | Response with items |
| `sim:inv-upd-item` | C→S | `SelectableItemUpdatePayload` | Select/lock update |
| `sim:inv-delete` | C→S | `DeleteItemsUpdatePayload` | Delete items |
| `sim:menu-error` | S→C | `ShowMenuErrorPayload` | Show error modal |
| `sim:hud-update` | S→C | `UpdateHudPayload` | HUD data update |
| `sim:player-settings-req` | C→S | `PlayerSettingsPayload` | Request settings |
| `sim:player-settings-upd` | C→S | `PlayerSettingsPayload` | Update settings |
| `sim:incubator-interact` | C→S | `InteractIncubatorSlotPayload` | Click incubator slot |
| `sim:incubator-open-info` | S→C | `OpenSlotInfoMenuPayload` | Open slot info |
| `sim:incubator-open-place` | S→C | `OpenSlotPlaceMenuPayload` | Open place menu |
| `sim:incubator-place` | C→S | `PlaceSlotOccupantPayload` | Place occupant |
| `sim:incubator-remove` | C→S | `RemoveSlotOccupantPayload` | Remove occupant |
| `sim:incubator-skip` | C→S | `SkipEggGrowingPayload` | Skip grow timer |
| `sim:incubator-items-req` | C→S | `RequestIncubatorSlotItemsPayload` | Request items for slot |
| `sim:incubator-items-res` | S→C | `RequestIncubatorSlotItemsPayload` | Response |
| `sim:auto-grower-open` | S→C | `OpenAutoGrowerMenuPayload` | Open auto-grower menu |
| `sim:auto-grower-fill` | C→S | `AutoGrowerFillEggsPayload` | Fill eggs |
| `sim:auto-grower-claim` | C→S | `AutoGrowerClaimAllPayload` | Claim all |
| `sim:auto-grower-update` | S→C | `UpdateAutoGrowerPayload` | Update state |
| `sim:donate-click` | C→S | `ClickDonateButtonPayload` | Click world donate button |
| `sim:tutorial-click` | C→S | `ClickTutorialButtonPayload` | Click tutorial button |
| `sim:shop-open` | S→C | `OpenShopMenuPayload` | Open shop menu |
| `sim:shop-buy` | C→S | `BuyShopProductPayload` | Buy shop product |

---

## 10. Inventory UI Framework

### 10.1 Architecture Overview

The inventory framework replaces the vanilla survival inventory with a custom
EngineX screen managed by both server and client:

```
Server                         Client
────────────────────────────── ──────────────────────────────
InventoryMenu (server)         InventoryMenuManager (Bean)
  └─ sends "sim:open-inv"         └─ blocks vanilla inventory
                                  └─ opens InventoryMenu (EngineX screen)
                                      ├─ left: player model + name
                                      ├─ right: active page content
                                      └─ sidebar: page icons
                                          ├─ AlienPage
                                          ├─ PetPage
                                          ├─ AuraPage
                                          ├─ OtherItemsPage
                                          └─ SettingsPage
```

### 10.2 Server Side

The server-side `InventoryMenu` (`plugin/.../player/inventory/InventoryMenu.java`)
builds the `OpenPlayerInventoryPayload` payload and sends it.  Listeners handle
item requests:

- `RequestLoadItemsAuraPayloadListener` — returns auras from `player.getAuras()`
- `RequestLoadItemsOtherPayloadListener` — returns pets from `player.getPets()`
- `RequestLoadItemsAlienPayloadListener` — returns aliens from `player.getAliens()`
- `RequestLoadItemsOtherPayloadListener` — returns non-categorized items

Each listener queries the player's inventory by section, paginates, and sends
back the response payload containing item DTOs, total count, and max selection.

Selection/lock/delete handlers validate every mutation server-side:

- `AuraSelectableItemUpdateListener` — validates selection limits, updates
  player's active aura, calls `AuraService.setSelected()`
- `PetSelectableItemUpdateListener / PetDeleteItemsListener` — same for pets
- `DeleteItemsUpdatePayloadAlienListener` — validates deletion, removes from
  inventory

### 10.3 Client Side

**`InventoryMenuManager`** (`mod/.../player/InventoryMenuManager.java`)
implements `Bean`.  It:

- Listens for `ScreenDisplay` events with `InventorySurvivalScreen` type →
  cancels them (blocks vanilla inventory)
- Listens for `"sim:open-inv"` message → opens or updates the `InventoryMenu`
- Exposes `open(UUID)` which sends `/inventory` as a chat command

**`InventoryMenu`** (`mod/.../player/InventoryMenu.java`) extends
`AbstractMenu`:

```java
public class InventoryMenu extends AbstractMenu {
    public void setPlayer(UUID playerId, String playerName, GameProfile profile);
    public void addPage(InventoryPage page);
    public void open();  // opens the active page (first by default)
}
```

**`InventoryPage`** (`mod/.../player/InventoryPage.java`) is the base page
type.  Each page has a `PageIconElement` for the sidebar navigation.

**`SelectablePage<T extends GameObject>`** (`mod/.../player/SelectablePage.java`)
is the reusable page for item collections:

```java
public abstract class SelectablePage<T extends GameObject> extends InventoryPage {
    protected final LazyVerticalScrollView<GridLayout> scroll;

    protected abstract SelectableItemElement<T> createElement(T item);
    protected abstract List<T> sort(Collection<T> items);
}
```

Features:

- **Lazy loading**: `open()` triggers `load(offset)` which sends
  `"sim:inv-items-req"` and awaits the response.  Scrolling triggers more
  loads until `totalCount == items.size()`.
- **Selection**: left click toggles `setSelected()` which checks
  `maxSelected` limit and sends `"sim:inv-upd-item"`.
- **Lock**: CTRL + left click toggles `setLocked()`.
- **Deletion**: right click (or shift+hover) marks for deletion; the red
  confirmed delete button opens a `ConfirmationModal`.

`AlienPage` configures which features are enabled:

```java
public class AlienPage extends SelectablePage<Alien> {
    public AlienPage(InventoryMenu menu) {
        super(menu, "alien", "Инопланетяне");
        setSelectionEnabled(false);   // aliens are not "equippable"
        setDeletionEnabled(true);     // can be deleted
        setLockEnabled(false);        // no locking needed
    }
}
```

**`SelectableItemElement<T>`** (`mod/.../player/SelectableItemElement.java`)
renders each item as a `Button` with:

- `CompoundDisplay` — renders `GameObject.getDisplay()` (texture, model, or item)
- Rarity-based outline gradient via `HasRarityElement`
- `Tooltip` on hover
- Click handling (left → select, CTRL+left → lock, right → delete mark)

### 10.4 Page Registration in AlienSimulatorMod

Pages are added to the inventory menu in the mod's `init()`:

```java
@Override
public void init() {
    super.init();
    InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();
    inventoryMenu.addPage(new AlienPage(inventoryMenu));
    inventoryMenu.addPage(new PetPage(inventoryMenu));
    inventoryMenu.addPage(new AuraPage(inventoryMenu));
    inventoryMenu.addPage(new OtherItemsPage(inventoryMenu));
    inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));
    inventoryMenu.addPage(new SettingsPage(inventoryMenu));
}
```

---

## 11. HUD & Notifications

### 11.1 Server-Driven HUD

The server updates the HUD via a scheduled task (`HudService`) that runs every
second.  The framework provides `HudUpdater.registerDataProvider(key, function)`
to associate a string key with a data-fetching function from `SimulatorPlayer`:

```java
// In AlienSimulatorModule.registerBeans()
hudUpdater.<AlienSimulatorPlayer>registerDataProvider("ethereum",
    player -> player.getResource("ethereum").getValue().getFormatted());
hudUpdater.<AlienSimulatorPlayer>registerDataProvider("money",
    player -> player.getResource("money").getValue().getFormatted());
hudUpdater.registerDataProvider("rebirth", SimulatorPlayer::getRebirth);
hudUpdater.registerDataProvider("playtime",
    player -> TimeUtils.formatDuration(TimeUnit.MILLISECONDS,
        player.getStatistic(StatisticsKey.PLAYTIME).toLong()));
```

Each tick, the updater calls all providers for all online players, bundles
the values, and sends them to the client via `"sim:hud-update"`.

### 11.2 Client HUD Wiring

On the client, `HudService` receives the updates.  The mod builds its HUD
layout in `init()`:

```java
HudService hudService = getBean(HudService.class);

// Main HUD (left side, persistent)
MainHud mainHud = hudService.getMainHud()
    .addBindElement(OPEN_WORLD_TELEPORT, AlienTexture.WORLD_BIND)
    .addBindElement(OPEN_INVENTORY, AlienTexture.INVENTORY_BIND)
    .addValueElement(0, new StaticValueElement("ethereum", "\uE1CF", "Эфириум"))
    .addValueElement(0, new StaticValueElement("rebirth", "\uE0CE", "Перерождения"))
    .addValueElement(1, new StaticValueElement("money", "\uE108", "Деньги"));

// Top HUD (center, temporary info)
TopHud topHud = hudService.getTopHud()
    .addValueElements(
        new StaticValueElement("playtime", "\uE0C3", "Время в игре", true),
        new StaticValueElement("top", "\uE120", "Место в топе", true)
    );

// Register updaters matching server data keys
hudService.registerHudUpdater("ethereum", String.class,
    data -> mainHud.updateText("ethereum", data));
hudService.registerHudUpdater("money", String.class,
    data -> mainHud.updateText("money", data));
hudService.registerHudUpdater("rebirth", int.class,
    data -> mainHud.updateText("rebirth", String.valueOf(data)));
hudService.registerHudUpdater("playtime", String.class,
    data -> topHud.updateText("playtime", data));
hudService.registerHudUpdater("top", int.class,
    data -> topHud.updateText("top", String.valueOf(data)));
```

### 11.3 Notifications

`NotificationService` on the server sends notifications via message channels.
The client's `NotificationService` displays `NotificationElement` popups with
icon, text, and optional progress line.

---

## 12. Persistence

### 12.1 Storage Layer

Player data is stored in MongoDB via Cristalix Core's `IPlayerDataService`.
The `MongoModule` connects and provides the data service.  Document I/O flows
through Core's generic JSON storage — the framework controls the document
shape.

### 12.2 Document Hierarchy

```
SimulatorPlayerDocument<T extends SimulatorPlayer>     (abstract)
├── id: UUID
├── purchasedDonate: Map<String, Integer>
├── statistics: Map<String, BigNumber>
├── resources: Set<GameResourceDocument>
├── lootBoxStore: PlayerLootBoxStoreDocument
├── settings: SimulatorPlayerSettingsDocument
└── inventory: SimulatorPlayerInventoryDocument
    └── items: Multimap<String, GameObjectDocument>    (polymorphic)

AlienSimulatorPlayerDocument extends SimulatorPlayerDocument<AlienSimulatorPlayer>
├── incubatorSlots: List<IncubatorSlotDocument>
├── autoGrowers: List<AutoGrowerDocument>
├── ores: List<OreDocument>
├── pickaxe: OrePickaxeDocument
└── ufo: UfoDocument
```

### 12.3 Polymorphic GameObjectDocument

**`GameObjectDocument<T>`** (`plugin/.../game/persistent/GameObjectDocument.java`)
uses Jackson's `@JsonTypeInfo` for polymorphic serialization:

```java
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
public abstract class GameObjectDocument<T extends GameObject> {
    // Each document has a "type" property in JSON
    // e.g., { "type": "alien", "name": "zorg", "id": "...", ... }

    public static final TypeRegistry<GameObjectDocument> REGISTRY =
        new TypeRegistry<>(GameObjectDocument.class, map -> {
            map.put(GameResource.TYPE, GameResourceDocument.class);
            map.put(Aura.TYPE, AuraDocument.class);
            map.put(Pet.TYPE, PetDocument.class);
        });
}
```

Each feature registers its type in both `GameObject.REGISTRY` and
`GameObjectDocument.REGISTRY`:

```java
// In AlienSimulatorModule.registerBeans()
GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
GameObjectDocument.REGISTRY.registerSubtype(Alien.TYPE, AlienDocument.class);
```

### 12.4 Document Read/Write Pattern

Each document subclass implements three methods:

```java
public class AlienDocument extends IdentifiableGameObjectDocument<Alien> {
    private Set<AlienEvolutionDocument> evolutions;
    private Set<StatDocument<?>> stats;
    private int tier;

    @Override
    protected Alien read() {
        return new Alien();  // creates empty instance
    }

    @Override
    protected void write(Alien object) {
        super.write(object);  // writes name + id
        setEvolutions(object.getEvolutions().stream()
            .map(AlienEvolutionDocument::from).collect(Collectors.toSet()));
        setStats(object.getStats().stream()
            .map(StatDocument::from).collect(Collectors.toSet()));
        setTier(object.getTier());
    }

    @Override
    protected void bind(Alien object) {
        object.setId(getId());  // restore immutable fields
        object.setName(getName());
        object.setEvolutions(getEvolutions().stream()
            .map(AlienEvolutionDocument::to).collect(Collectors.toSet()));
        object.setStats(getStats().stream()
            .map(StatDocument::to).collect(Collectors.toSet()));
        object.setTier(getTier());
        // Display fields are NOT restored — they come from normalize()
    }
}
```

The static `GameObjectDocument.from()` / `GameObjectDocument.to()` factory
methods handle the polymorphic dispatch:

```java
// Save
GameObjectDocument<Alien> doc = GameObjectDocument.from(alien);
// type in JSON = "alien", class = AlienDocument

// Load
Alien alien = GameObjectDocument.to(alienDocument);
// reads the "type" field, instantiates AlienDocument, calls read() + bind()
```

### 12.5 Player Document Read/Write

`SimulatorPlayerDocument` converts the entire player state:

```java
// Save
AlienSimulatorPlayerDocument doc = new AlienSimulatorPlayerDocument();
doc.write(player);
// doc is now ready for serialization and storage

// Load
AlienSimulatorPlayerDocument doc = objectMapper.readValue(json, AlienSimulatorPlayerDocument.class);
AlienSimulatorPlayer player = doc.read();
// After read(): active aura/pet IDs restored from selected flags
// Then normalize() is called to resolve display fields
```

---

## 13. Visual World Objects

### 13.1 Pattern Overview

World-space interactive objects (donate buttons, tutorial buttons, world text,
incubator slots, ore recycler bars) follow a consistent pattern:

```
Server                                      Client
──────────────────────────────              ──────────────────────────────
Config → VisualObjectConfig                VisualObjectService (client Bean)
  └─ List<*Definition>                       └─ registerVisualType(type, dataClass)
      │                                      └─ registerManager(manager)
      ▼                                          │
VisualObjectService (server)                      ▼
  └─ serialize definitions →                 VisualManager
     "sim:visual-object" messages               └─ create() / update() / destroy()

The server reads config definitions and ships them to the client.
The client renders them in world space at the configured position.
```

### 13.2 Server Side

On the server, a manager reads its config and sends visual data:

```java
public class DonateButtonManager {
    private final VisualObjectService visualObjectService;

    public void init() {
        DonateButtonConfig config = configSupplier.get();
        for (DonateButtonDefinition def : config.getButtons()) {
            ObjectData data = new DonateButtonData(def.getName(), def.getDisplayName(),
                def.getPrice(), def.getProductId(), def.getPosition());
            visualObjectService.sendCreate(player, data);
        }
    }
}
```

The `VisualObjectService` (`plugin/.../visual/VisualObjectService.java`)
sends `"sim:visual-object"` messages with serialized data objects.  Each data
class is registered in Jackson for polymorphic serialization.

### 13.3 Client Side

On the client, `VisualObjectService` (`mod/.../visual/VisualObjectService.java`)
implements `Bean`.  Types and managers are registered:

```java
// In AlienSimulatorMod.registerBeans()
VisualObjectService visualObjectService = getBean(VisualObjectService.class);
visualObjectService.registerVisualType(DonateButtonData.TYPE, DonateButtonData.class);
visualObjectService.registerVisualType(WorldTextData.TYPE, WorldTextData.class);
visualObjectService.registerVisualType(TutorialButtonData.TYPE, TutorialButtonData.class);
visualObjectService.registerVisualType(IncubatorSlotData.TYPE, IncubatorSlotData.class);
visualObjectService.registerVisualType(OreRecyclerBarData.TYPE, OreRecyclerBarData.class);

visualObjectService.registerManager(donateButtonManager);
visualObjectService.registerManager(worldTextManager);
visualObjectService.registerManager(tutorialButtonManager);
visualObjectService.registerManager(incubatorSlotManager);
visualObjectService.registerManager(oreRecyclerBarManager);
```

Each `VisualManager` (e.g. `DonateButtonManager` on the client) implements the
interface:

```java
public interface VisualManager {
    void create(ObjectData data);
    void update(ObjectData data);
    void destroy(ObjectData data);
}
```

The client manager creates EngineX elements at the specified world position
using `WorldContext` to render in the 3D world.  For example, `DonateButtonManager`
renders model-based buttons that players can click.

### 13.4 Visual Data Flow

```
1. Player joins world
2. Server sends existing visual definitions via "sim:visual-object"
3. Client VisualObjectService dispatches to registered VisualManager.create()
4. Manager creates EngineX element at configured world position/rotation/scale
5. On config reload, server sends updates → VisualManager.update()
6. On world leave, → VisualManager.destroy()
```

---

## 14. How Alien-Simulator Wires It All Together

This section traces through the alien-simulator boot sequence to show how
every piece connects.

### 14.1 Plugin Init

```java
// AlienSimulatorPlugin.init()
public void init() {
    // Step 1: ObjectMapper with all polymorphic type registrations
    ObjectMapperModule objectMapperModule = registerModule(new ObjectMapperModule())
        .configure(builder -> {
            // Register every data type for polymorphic JSON
            builder.registerSubtypes(
                new NamedType(DonateButtonData.class, DonateButtonData.TYPE),  // "donate-button"
                new NamedType(WorldTextData.class, WorldTextData.TYPE),        // "world-text"
                new NamedType(IncubatorSlotData.class, IncubatorSlotData.TYPE),// "incubator-slot"
                new NamedType(OreRecyclerBarData.class, OreRecyclerBarData.TYPE),
                new NamedType(GameEgg.class, GameEgg.TYPE),                   // "egg"
                new NamedType(Alien.class, Alien.TYPE),                       // "alien"
                new NamedType(Ore.class, Ore.TYPE),                           // "ore"
                new NamedType(RawOreItem.class, RawOreItem.TYPE),
                new NamedType(OrePickaxe.class, OrePickaxe.TYPE),
                new NamedType(Ufo.class, Ufo.TYPE),
                new NamedType(Evolite.class, Evolite.TYPE),
                // + document classes for persistence
                new NamedType(GameEggDocument.class, GameEgg.TYPE),
                new NamedType(AlienDocument.class, Alien.TYPE),
                // ...
            );
        });
    ObjectMapper objectMapper = objectMapperModule.buildMapper();

    // Step 2: Config module — registers all config keys
    AlienConfigModule configModule = registerModule(new AlienConfigModule(objectMapper));

    // Step 3: MongoDB connection
    registerModule(new MongoModule(this, objectMapper, configModule.getMongoConfig()));

    // Step 4: Wada mod loader
    registerModule(new WadaModule(this));

    // Step 5: Simulator module — wire all services
    registerModule(new AlienSimulatorModule(this, objectMapper, configModule));
}
```

### 14.2 Config Module

`AlienConfigModule` extends `ConfigModule` and registers feature configs:

```java
@Override
protected void registerConfigs(ConfigurationService service) {
    super.registerConfigs(service);  // 15+ framework configs
    this.eggConfig   = service.registerConfig(GameEggConfig.class, "simulator.egg");
    this.alienConfig = service.registerConfig(AlienConfig.class, "simulator.alien");
    this.shopConfig  = service.registerConfig(ShopConfig.class, "simulator.shop");
    this.incubatorConfig = service.registerConfig(IncubatorConfig.class, "simulator.incubator");
    this.autoGrowerConfig = service.registerConfig(AutoGrowerConfig.class, "simulator.incubator.autoGrower");
    this.oreConfig   = service.registerConfig(OreConfig.class, "simulator.ore");
    this.donateButtonConfig = service.registerConfig(DonateButtonConfig.class, "simulator.visual.donateButton");
    this.tutorialButtonConfig = service.registerConfig(TutorialButtonConfig.class, "simulator.visual.tutorialButton");
    this.visualTextConfig = service.registerConfig(VisualTextConfig.class, "simulator.visual.text");
}
```

### 14.3 Simulator Module

`AlienSimulatorModule.registerBeans()` is where all feature wiring happens:

```java
@Override
protected void registerBeans() {
    // --- Register types for polymorphic serialization ---
    GameObject.REGISTRY.registerSubtype(GameEgg.TYPE, GameEgg.class);
    GameObject.REGISTRY.registerSubtype(Alien.TYPE, Alien.class);
    GameObject.REGISTRY.registerSubtype(Ore.TYPE, Ore.class);
    // ... all 7 game object types
    GameObjectDocument.REGISTRY.registerSubtype(GameEgg.TYPE, GameEggDocument.class);
    // ... all 7 document types

    // --- Register configs with GameObjectService ---
    gameObjectService.registerConfig(configModule.getAlienConfig());
    gameObjectService.registerConfig(configModule.getEggConfig());
    gameObjectService.registerConfig(configModule.getOreConfig());

    // --- Register factories ---
    gameObjectService.registerFactory(new AlienFactory(gameObjectService));
    gameObjectService.registerFactory(new GameEggFactory(gameObjectService));
    gameObjectService.registerFactory(new OreFactory());
    gameObjectService.registerFactory(new RawOreItemFactory());
    gameObjectService.registerFactory(new OrePickaxeFactory());
    gameObjectService.registerFactory(new UfoFactory());
    gameObjectService.registerFactory(new EvoliteFactory());

    // --- Create domain services ---
    this.alienService = new AlienService(configModule.getAlienConfig());
    Bukkit.getScheduler().runTaskTimer(plugin, alienService::produceResources, 0, 20);

    this.incubatorService = new IncubatorService(
        visualObjectService, worldService, gameObjectService,
        (AlienSimulatorPlayerService) playerService, configModule.getIncubatorConfig());

    this.eggHatchingService = new EggHatchingService(gameObjectService, incubatorService);
    Bukkit.getScheduler().runTaskTimer(plugin, eggHatchingService::hatch, 0, 20);

    this.autoGrowerService = new AutoGrowerService(
        worldService, gameObjectService, incubatorService,
        configModule.getAutoGrowerConfig());
    Bukkit.getScheduler().runTaskTimer(plugin, autoGrowerService::process, 0, 20 * 3);

    this.oreService = new OreService(worldService, playerService,
        gameObjectService, configModule.getOreConfig());
    this.oreRecyclingService = new OreRecyclingService(
        visualObjectService, worldService, playerService,
        gameObjectService, configModule.getOreConfig());
    Bukkit.getScheduler().runTaskTimer(plugin, oreRecyclingService::processRecycling, 0, 20);

    this.ufoService = new UfoService(oreService, gameObjectService);
    Bukkit.getScheduler().runTaskTimer(plugin, ufoService::tick, 0, 1);

    // --- Create world visual managers ---
    this.donateButtonManager = new DonateButtonManager(
        visualObjectService, worldService, donateService, configModule.getDonateButtonConfig());
    this.tutorialButtonManager = new TutorialButtonManager(
        visualObjectService, worldService, configModule.getTutorialButtonConfig());
    this.visualTextManager = new VisualTextManager(
        visualObjectService, worldService, configModule.getVisualTextConfig());

    // --- Create server-side menus ---
    this.shopMenu = new ShopMenu(shopService, menuService, messageService);
    this.incubatorSlotMenu = new IncubatorSlotMenu(
        incubatorService, donateService, messageService);
    this.autoGrowerMenu = new AutoGrowerMenu(
        autoGrowerService, playerService, messageService);

    // --- Register donation processors ---
    donateService.registerProcessor(new AutoGrowerDonateProcessor());
    donateService.registerProcessor(new DonatePickaxeDonateProcessor(gameObjectService, oreService));
    donateService.registerProcessor(new DonateUfoDonateProcessor(gameObjectService, ufoService));

    // --- HUD data providers ---
    hudUpdater.<AlienSimulatorPlayer>registerDataProvider("ethereum",
        p -> p.getResource("ethereum").getValue().getFormatted());
    hudUpdater.<AlienSimulatorPlayer>registerDataProvider("money",
        p -> p.getResource("money").getValue().getFormatted());
    hudUpdater.registerDataProvider("rebirth", SimulatorPlayer::getRebirth);
    hudUpdater.registerDataProvider(StatisticsKey.PLAYTIME,
        p -> TimeUtils.formatDuration(TimeUnit.MILLISECONDS, p.getStatistic(StatisticsKey.PLAYTIME).toLong()));
}
```

### 14.4 Client Mod

`AlienSimulatorMod` registers client-side UI and managers:

```java
@Override
protected void registerBeans() {
    super.registerBeans();                              // framework beans
    registerBean(new PetService());
    registerBean(new ModelPreviewer());
    registerBean(new ShopMenuManager());
    DonateButtonManager donateButtonManager = registerBean(new DonateButtonManager());
    WorldTextManager worldTextManager = registerBean(new WorldTextManager());
    TutorialButtonManager tutorialButtonManager = registerBean(new TutorialButtonManager());
    IncubatorSlotManager incubatorSlotManager = registerBean(new IncubatorSlotManager());
    OreRecyclerBarManager oreRecyclerBarManager = registerBean(new OreRecyclerBarManager());

    // Register client-side visual types
    VisualObjectService vos = getBean(VisualObjectService.class);
    vos.registerVisualType(DonateButtonData.TYPE, DonateButtonData.class);
    vos.registerVisualType(WorldTextData.TYPE, WorldTextData.class);
    vos.registerVisualType(TutorialButtonData.TYPE, TutorialButtonData.class);
    vos.registerVisualType(IncubatorSlotData.TYPE, IncubatorSlotData.class);
    vos.registerVisualType(OreRecyclerBarData.TYPE, OreRecyclerBarData.class);
    vos.registerManager(donateButtonManager);
    vos.registerManager(worldTextManager);
    vos.registerManager(tutorialButtonManager);
    vos.registerManager(incubatorSlotManager);
    vos.registerManager(oreRecyclerBarManager);
}

@Override
public void init() {
    super.init();
    // Build inventory menu pages
    InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();
    inventoryMenu.addPage(new AlienPage(inventoryMenu));
    inventoryMenu.addPage(new PetPage(inventoryMenu));
    inventoryMenu.addPage(new AuraPage(inventoryMenu));
    inventoryMenu.addPage(new OtherItemsPage(inventoryMenu));
    inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));
    inventoryMenu.addPage(new SettingsPage(inventoryMenu));

    // Build HUD
    HudService hudService = getBean(HudService.class);
    MainHud mainHud = hudService.getMainHud()
        .addBindElement(OPEN_WORLD_TELEPORT, AlienTexture.WORLD_BIND)
        .addBindElement(OPEN_INVENTORY, AlienTexture.INVENTORY_BIND)
        .addValueElement(0, new StaticValueElement("ethereum", "\uE1CF", "Эфириум"))
        .addValueElement(0, new StaticValueElement("rebirth", "\uE0CE", "Перерождения"))
        .addValueElement(1, new StaticValueElement("money", "\uE108", "Деньги"));
    TopHud topHud = hudService.getTopHud()
        .addValueElements(
            new StaticValueElement("playtime", "\uE0C3", "Время в игре", true),
            new StaticValueElement("top", "\uE120", "Место в топе", true));

    hudService.registerHudUpdater("ethereum", String.class,
        data -> mainHud.updateText("ethereum", data));
    hudService.registerHudUpdater("money", String.class,
        data -> mainHud.updateText("money", data));
    hudService.registerHudUpdater("rebirth", int.class,
        data -> mainHud.updateText("rebirth", String.valueOf(data)));
    hudService.registerHudUpdater("playtime", String.class,
        data -> topHud.updateText("playtime", data));
    hudService.registerHudUpdater("top", int.class,
        data -> topHud.updateText("top", String.valueOf(data)));
}
```

### 14.5 End-to-End: Hatching an Alien

This traces the full flow of buying an egg from the shop, placing it in an
incubator, waiting for it to hatch, and having the alien produce resources.

```
1. BUY EGG
   Player clicks NPC → PlayerFlexibleNpcInteractShopEventListener
     → opens ShopMenu (server sends "sim:shop-open")
   Player buys egg → BuyShopProductPayload
     → ShopHandler (EggShopHandler) creates GameEgg via GameEggFactory
     → gameObjectService.create(eggDefinition)
         → GameEggFactory.create() → new GameEgg with UUID + random evolutions
     → playerService.addItem(player, egg)

2. PLACE EGG IN INCUBATOR
   Player clicks incubator slot → InteractIncubatorSlotPayload
     → InteractIncubatorSlotPayloadListener
         → IncubatorSlotMenu opens (sends "sim:incubator-open-place")
   Player selects egg → PlaceSlotOccupantPayload
     → PlaceSlotOccupantPayloadListener
         → incubatorService.placeOccupant(slot, egg)
         → egg.setGrowStartTime(System.currentTimeMillis())

3. HATCH
   EggHatchingService.hatch() runs every 20 ticks:
     for each slot with a growing egg:
       if egg.getGrowEndTime() < System.currentTimeMillis():
         → eggHatchingService.hatchEgg(slot)
             → GameEgg → AlientFactory.create(alienDefinition)
             → playerService.addItem(player, alien)
             → slot.clearOccupant()
             → visual update

4. PRODUCE RESOURCES
   AlienService.produceResources() runs every 20 ticks:
     for each online player:
       for each incubator slot with an alien:
         amount = player.calculate(alien.getProductionAmount(), "production-amount")
         if player.getStatValue("double-chance") < random:
           amount.multiply(2)
         player.addResource("ethereum", amount)

5. SELL
   Player walks over tycoon plate → PlayerTycoonPlateCollisionSellEventListener
     → alienService.sellResources(player)
         → moves ethereum → money
```

---

## 15. Key Design Decisions

### 15.1 No DI Container

All dependency injection is manual.  Modules instantiate services with `new`
and pass constructor arguments explicitly.  This was chosen because:

- The dependency graph is small and fixed (no dynamic discovery needed).
- Services have simple lifecycles (init, destroy).
- Explicit wiring makes the boot sequence easy to read and debug.

### 15.2 Config Supplier Over Direct Config

Config values are never cached directly.  Every service uses
`ConfigSupplier<T>` so that `reload` at runtime works without server restart.
This is enforced by the pattern — services that cache derived state register
`onReload` callbacks.

### 15.3 TypeRegistry for Polymorphism

Instead of a DI container or service locator, the framework uses
`TypeRegistry<T>` to map string type names (from JSON) to concrete classes.
This is used at four levels:

1. `GameObject.REGISTRY` — runtime type identity
2. `GameObjectDocument.REGISTRY` — persistence type mapping
3. `Stat.REGISTRY` — stat subclass resolution
4. `Display.REGISTRY` — visual type resolution

### 15.4 Three-Phase Player Init

Player initialization is split into three phases because the data needed at
each phase becomes available at different times:

- **Phase 1** (after document load) — inventory, stats, resources
- **Phase 2** (after join event) — health, location, resource pack
- **Phase 3** (after `"sim:mod-loaded"`) — visual sync, settings

This prevents race conditions where the client isn't ready for visual data.

### 15.5 Server-Authoritative UI

All inventory mutations are validated on the server.  The client sends
payloads describing the intended action; the server checks limits, validates
selection constraints, and applies changes.  The client never mutates
authoritative state directly.

### 15.6 Polymorphic Persistence

`GameObjectDocument` uses Jackson's `@JsonTypeInfo` to store different
document types in the same collection.  This allows the player data document
to hold heterogeneous items (aura, pet, alien, egg, ore, etc.) in a single
`items` field without schema migration when new types are added.
