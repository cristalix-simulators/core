# Simulator Core — Complete Usage Guide

This document explains how to use the `simulator-core` framework to build
Cristalix simulator plugins and mods.  It covers the module layout, core
abstractions, server/client lifecycle, configuration, persistence, the
inventory UI framework, and how to create new features.

---

## 1. Overview

`simulator-core` is a multi-module framework for Cristalix simulators.  It
enforces a strict three-layer architecture:

| Layer | Module(s) | Java | Responsibilities |
|-------|-----------|------|------------------|
| **Commons** | `commons`, `aura:commons`, `pet:commons` | 8 | Domain interfaces, value objects, DTO payloads, stat/rarity model, visual descriptors. No runtime dependencies (no Bukkit, no EngineX). |
| **Plugin** (server) | `plugin`, `aura:plugin`, `pet:plugin` | 25 | Bukkit/Core API integration, config loading, persistence, commands, event listeners, message handlers, authoritative game state. |
| **Mod** (client) | `mod`, `aura:mod`, `pet:mod` | 8 | EngineX screens, HUDs, keybinds, notifications, client-side message requests. No server APIs. |

**Golden rule**: commons knows nothing about plugin or mod.  Plugin never
imports EngineX.  Mod never imports Bukkit or Core server APIs.

---

## 2. Project Structure

```
simulator-core/
├── build.gradle.kts              # Root build (Lombok, publishing)
├── settings.gradle.kts           # Module declarations
├── AGENTS.md                     # AI agent guidance
├── USAGE.md                      # ← you are here
├── commons/                      # Shared Java 8 contracts
│   └── src/main/java/.../
│       ├── game/                 # GameObject, GameObjectDefinition, IdentifiableGameObject
│       ├── stat/                 # Stat, FlatStat, PercentStat, StatHolder, StatProvider
│       ├── stat/range/           # StatRange, FlatStatRange, PercentStatRange, StatRangeSet
│       ├── rare/                 # Rarity (enum), HasRarity, HasRarityDefinition
│       ├── number/               # BigNumber
│       ├── random/               # IntRange, DoubleRange
│       ├── visual/display/       # Display, TextureDisplay, ModelDisplay, ItemDisplay
│       ├── player/inventory/     # Payload DTOs (OpenPlayerInventoryPayload, etc.)
│       ├── menu/payload/         # ShowMenuErrorPayload
│       ├── lootbox/              # LootBox domain, DTOs
│       ├── donate/payload/       # BuyDonateProductPayload, RequestDonateProductPayload
│       ├── notification/         # Notification DTO
│       ├── player/               # SimulatorPlayerSettings
│       ├── world/                # WorldData
│       ├── util/                 # WeightedRandomPicker, NumberUtils
│       └── TypeRegistry.java
├── plugin/                       # Server Java 25
│   └── src/main/java/.../
│       ├── SimulatorPlugin.java  # Plugin base class
│       ├── AppModule.java        # Lifecycle interface
│       ├── SimulatorModule.java  # Composition root
│       ├── config/               # ConfigModule, ReloadConfigCommand
│       ├── database/             # MongoModule, MongoConfig
│       ├── player/               # SimulatorPlayer, factories, services, persistence
│       ├── game/                 # GameObjectService, GameObjectFactory, GameObjectConfig
│       │   ├── persistent/       # GameObjectDocument, IdentifiableGameObjectDocument
│       │   ├── aura/             # AuraFactory, AuraService, config, listeners
│       │   ├── pet/              # PetFactory, PetService, config, listeners
│       │   ├── resource/         # GameResourceFactory, GameResourceService, config
│       │   └── perk/             # PerkDefinition
│       ├── stat/                 # StatService, config, persistence
│       ├── visual/               # VisualObjectService, DisplayMixin
│       ├── leaderboard/          # LeaderboardService, commands, data providers
│       ├── donate/               # DonateService, commands, listeners
│       ├── lootbox/              # LootBoxService, config, adapters, listeners
│       ├── rebirth/              # RebirthService, menu, commands
│       ├── menu/                 # MenuService (server)
│       ├── settings/             # PlayerSettingsService, persistence
│       ├── notification/         # NotificationService
│       ├── permission/           # PermissionService
│       ├── resourcepack/         # ResourcePackService
│       ├── core/realm/           # RealmInitializer
│       └── world/                # SimulatorWorldService
├── mod/                          # Client Java 8 EngineX
│   └── src/main/java/.../
│       ├── SimulatorMod.java     # Mod base class
│       ├── Bean.java             # Client lifecycle interface
│       ├── SimulatorTexture.java
│       ├── player/               # InventoryMenu, InventoryPage, SelectablePage,
│       │                         # SelectableItemElement, PageIconElement,
│       │                         # InventoryMenuManager, SettingsPage, HUD
│       ├── element/              # AbstractMenu, AbstractModal, MenuManager,
│       │                         # CompoundDisplay, HasRarityElement, HudService,
│       │                         # LoadingContainer, Tooltip, ConfirmationModal,
│       │                         # ErrorModal, Header/Footer, etc.
│       ├── lootbox/              # LootBoxMenu, LootBoxMenuManager, SlotElement
│       ├── rebirth/              # RebirthMenu, RebirthMenuManager
│       ├── tutorial/             # TutorialService, TutorialSequence, TutorialModal
│       ├── visual/               # VisualManager, VisualObjectService, ClientItemDisplay
│       ├── notification/         # NotificationService, NotificationElement
│       ├── settings/             # KeyBind
│       ├── world/                # WorldInfoElement, TeleportWorldMenu
│       └── util/                 # RandomUtils, CooldownUtils, MessageUtils
├── aura/                         # Feature: Aura
│   ├── commons/                  # Aura.java (Java 8)
│   └── mod/                      # AuraPage.java (Java 8)
├── pet/                          # Feature: Pet
│   ├── commons/                  # Pet.java (Java 8)
│   └── mod/                      # PetPage.java, PetService.java (Java 8)
└── docs/
    └── architecture.md           # Full architecture reference
```

### Dependency Graph

```
  commons
  ^     ^
  |     |
plugin  mod
  ^     ^
  |     |
  |     +---- aura:mod  (mod + aura:commons)
  |     +---- pet:mod   (mod + pet:commons)
  |
  +---- aura:plugin  (plugin + aura:commons)
  +---- pet:plugin   (plugin + pet:commons)

  aura:commons ----+
                   +---- pet:commons
  (no deps on plugin or mod)
```

### Java Version Boundaries

Modules targeting **Java 8** (`sourceCompatibility = 1.8`):
`commons`, `mod`, `aura:commons`, `aura:mod`, `pet:commons`, `pet:mod`

Modules targeting **Java 25**:
`plugin`, `aura:plugin` (commented out from publishing), `pet:plugin`

Do not use Java 25 language features (records, `var`, `String.formatted`,
virtual threads) in Java 8 modules.

---

## 3. Quick Start — Minimal Setup

### 3.1 Concrete Plugin

```java
package my.simulator;

import dev.matswuuu.simulator.SimulatorPlugin;
import tools.jackson.databind.ObjectMapper;

public class MyPlugin extends SimulatorPlugin {

    @Override
    public void init() {
        ObjectMapper objectMapper = new ObjectMapper();
        ConfigModule configModule = new MyConfigModule(objectMapper);
        registerModule(configModule);
        registerModule(new MySimulatorModule(this, objectMapper, configModule));
    }

}
```

### 3.2 Concrete Config Module

```java
package my.simulator;

import tools.jackson.databind.ObjectMapper;

public class MyConfigModule extends ConfigModule {

    public MyConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
        // or: super(objectMapper, token, gitUrl, branch);
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);  // registers all built-in configs
        // register your own configs:
        // this.myCustomConfig = service.registerConfig(MyConfig.class, "my.feature");
    }

}
```

### 3.3 Concrete Simulator Module

```java
package my.simulator;

import dev.matswuuu.simulator.SimulatorModule;
import dev.matswuuu.simulator.player.EventPlayerInitializer;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import tools.jackson.databind.ObjectMapper;
import org.bukkit.plugin.Plugin;

public class MySimulatorModule extends SimulatorModule<MyConfigModule> {

   public MySimulatorModule(Plugin plugin, ObjectMapper objectMapper,
                            MyConfigModule configModule) {
      super(plugin, objectMapper, configModule);
   }

   @Override
   protected SimulatorPlayerFactory<?> getPlayerFactory() {
      return new MyPlayerFactory();
   }

   @Override
   protected SimulatorPlayerInitializer<?> getPlayerInitializer() {
      return new MyPlayerInitializer(/* services */);
   }

   @Override
   protected SimulatorPlayerService<?> getPlayerService() {
      return new MyPlayerService(/* ... */);
   }

   @Override
   protected void registerBeans() {
      // nothing for server-side; this is called before player factory init
   }

   @Override
   protected void registerEventListeners(PluginManager pluginManager) {
      super.registerEventListeners(pluginManager);
      // your own Bukkit listeners
   }

   @Override
   protected void registerMessageListeners(MessageService messageService) {
      super.registerMessageListeners(messageService);
      // your own message payload listeners
   }

   @Override
   protected void registerCommands(IBukkitCommanderService commanderService) {
      super.registerCommands(commanderService);
      // your own commands
   }

}
```

### 3.4 Concrete Mod

```java
package my.simulator;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.settings.KeyBind;
import org.lwjgl.input.Keyboard;

public class MyMod extends SimulatorMod {

    @Override
    public String getBindCategory() {
        return "Мой симулятор";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();  // registers built-in beans
        // registerBean(new MyBean());
    }

    @Override
    protected void registerBinds() {
        super.registerBinds();  // registers built-in binds (E, Q, H)
        // CUSTOM_BIND = KeyBind.of("Моя кнопка", Keyboard.KEY_R, () -> { ... });
    }

    @Override
    public void init() {
        // Called after beans are initialized, before mod-loaded message
    }
}
```

---

## 4. Build Integration

Depend on published modules from your own project:

```kotlin
// build.gradle.kts
repositories {
    mavenLocal()
    mavenCentral()
    maven { url = uri("https://repo.c7x.dev/repository/maven-public") }
}

dependencies {
    implementation("dev.matswuuu.simulator:plugin:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:commons:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-commons:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:pet-commons:1.0.0-SNAPSHOT")
    // client-side only:
    implementation("dev.matswuuu.simulator:mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:aura-mod:1.0.0-SNAPSHOT")
    implementation("dev.matswuuu.simulator:pet-mod:1.0.0-SNAPSHOT")
}
```

Publish modules locally:

```
./gradlew publishModulesToMavenLocal
```

---

## 5. Core Abstractions

### 5.1 Game Object System (`GameObject` / `GameObjectDefinition` / `GameObjectFactory` / `GameObjectService`)

This is the central pattern for all collectible/equippable items (auras, pets,
resources, etc.).

**`GameObject`** (`commons/.../game/GameObject.java`):
Base interface visible on both server and client.  `getName()` is the unique
config key.  `getDisplay()` returns the visual descriptor (`TextureDisplay`,
`ModelDisplay`, or null).

```java
public interface GameObject {
    TypeRegistry<GameObject> REGISTRY = new TypeRegistry<>(GameObject.class);
    String getName();
    String getDisplayName();
    String getDescription();
    default List<String> getExtraDescription() { return List.of(); }
    default Display getDisplay() { return null; }
}
```

**`IdentifiableGameObject`** adds a `UUID getId()` — used for items that can
have multiple instances (auras, pets).

**`GameObjectDefinition<T>`** (`plugin/.../game/GameObjectDefinition.java`):
A config-defined blueprint.  Holds the static data (display name, description,
rarity, stat ranges) that comes from config files.

```java
public interface GameObjectDefinition<T extends GameObject> {
    String getName();
    String getDisplayName();
    String getDescription();
    default boolean supports(GameObject object) { ... }
}
```

**`GameObjectFactory<P, T>`** (`plugin/.../game/GameObjectFactory.java`):
Creates runtime `GameObject` instances from definitions.  Two methods:

- `create(P definition)` — builds a new object with randomized stats and a UUID
- `normalize(P definition, T object)` — refreshes display fields from config
  (for example, resolves texture URLs, copies display name and description)

```java
public interface GameObjectFactory<P, T extends GameObject> {
    Class<?> getDefinitionType();
    T create(P definition);
    void normalize(P definition, T object);
}
```

**`GameObjectConfig`** (`plugin/.../game/GameObjectConfig.java`):
A config root that exposes a collection of definitions.

```java
public interface GameObjectConfig {
    Collection<? extends GameObjectDefinition<?>> getDefinitions();
}
```

**`GameObjectService`** (`plugin/.../game/GameObjectService.java`):
Server-side central registry.  Indexes definitions by name and factories by
definition type.

```java
gameObjectService.registerConfig(configModule.getAuraConfig());   // caches definitions + onReload
gameObjectService.registerFactory(new AuraFactory());             // indexes factory

Aura aura = gameObjectService.create("fire_aura");               // by definition name
gameObjectService.normalize(aura);                                // refresh display fields
```

### 5.2 Config System (`ConfigSupplier<T>`)

All configs are loaded through `ConfigModule` and exposed as `ConfigSupplier<T>`.
A `ConfigSupplier` wraps the latest reloaded config value and supports
`onReload(oldCallback, newCallback)` for cache invalidation.

```java
// In ConfigModule:
this.auraConfig = service.registerConfig(AuraConfig.class, "simulator.aura");

// In a service:
public class AuraService {
    public AuraService(ConfigSupplier<AuraConfig> config) {
        config.onReload(
            old -> clearCache(),
            updated -> rebuildCache(updated)
        );
    }
}
```

Never cache the config value permanently — always go through
`ConfigSupplier.get()` or use `onReload` to rebuild derived state.

### 5.3 Player Model (`SimulatorPlayer` / `SimulatorPlayerDocument`)

**`SimulatorPlayer`** (`plugin/.../player/SimulatorPlayer.java`):
Abstract server-side player model attached via
`player.setBungeePlayer(simulatorPlayer)`.  Implements `StatHolder`,
`ResourcePlayer`, `AuraPlayer`, `PetPlayer`, `RebornPlayer`.

```java
public abstract class SimulatorPlayer
        implements StatHolder, RebornPlayer, ResourcePlayer, AuraPlayer, PetPlayer {

    protected final UUID id;
    protected SimulatorPlayerInventory inventory;
    protected Map<String, Integer> purchasedDonate;
    protected Map<String, BigNumber> statistics;
    protected int rebirth;
    protected int rebirthPoints;
    protected Map<String, GameResource> resources;
    protected UUID activeAuraId;
    protected Set<UUID> activePetIds;
    protected PlayerLootBoxStore lootBoxStore;
    protected SimulatorPlayerSettings settings;

    public abstract SimulatorPlayerInventory createInventory();
    public abstract SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument();
}
```

Key behaviors:
- `getStatValue(statName)` — computes base stat + provider contributions with caching
- Aura and pet stat providers are registered automatically in the constructor
- `invalidateStatCache()` — called when auras/pets change

**`SimulatorPlayerDocument<T>`** (`plugin/.../player/persistence/`):
Abstract persistence DTO with `write(T)` / `read()` for MongoDB serialization.

**`SimulatorPlayerInventory`** (`plugin/.../player/SimulatorPlayerInventory.java`):
Typed `Multimap<String, GameObject>` with per-section limits.  Sections are
determined by `GameObject.REGISTRY.getSubtype()` — aura items go to `"aura"`,
pet items to `"pet"`, everything else to `"other"`.

### 5.4 Stat System

**`Stat`** (abstract, `commons/.../stat/Stat.java`):
Base class with name, displayName, abstract `getValue()`, `getDisplayValue()`,
`merge()`, `copy()`.  Uses `TypeRegistry<Stat>` for polymorphic serialization.

**`FlatStat`**: `value`, `minValue`, `maxValue`.  TYPE = `"flat"`.

**`PercentStat`**: value is stored as a fraction (0.05 = 5%).  TYPE = `"percent"`.

**`StatRange`** (abstract, `commons/.../stat/range/`):
Config-time range from which a concrete stat is randomly generated.

- `FlatStatRange`: wraps `DoubleRange value`
- `PercentStatRange`: wraps `DoubleRange value`
- `StatRangeSet`: wraps `IntRange count` + `Set<StatRange<?>>` — generates a
  random subset on `random()` and clamps values on `normalize()`

**`StatHolder`** (`commons/.../stat/StatHolder.java`):
Interface implemented by `SimulatorPlayer`.  Manages base stats and
`StatProvider` registrations.  `getStatValue(name)` merges base + provider stats.

**`StatProvider`** (`@FunctionalInterface`):
Returns a `Collection<Stat>`.  Used by aura and pet active sets to contribute
stats to the player.

### 5.5 Rarity

**`Rarity`** enum (`commons/.../rare/Rarity.java`):

```
COMMON    (§7)    Обычная
RARE      (¨2a65bd) Редкая
EPIC      (¨7e4aec) Эпическая
LEGENDARY (¨ffc942) Легендарная
MYTHIC    (¨e73d4b) Мифическая
SECRET    (¨8cb8ff) Секретная
```

`HasRarity` / `HasRarityDefinition` interfaces provide `getRarity()` and default
`getExtraDescription()` that formats the colored rarity name.

### 5.6 Visual Displays

**`Display`** (`commons/.../visual/display/Display.java`):
Marker interface with `REGISTRY`.

**`TextureDisplay`**: `path`, `hash`.  Used for 2D textures (auras, items).

**`ModelDisplay`**: `path`, `texturePath`, `animation`, `scale`, `baseSize`,
`pos[]`, `rotation[]`.  Used for 3D models (pets).

**`ItemDisplay`**: Interface for Bukkit item-based displays.

`GameObject.getDisplay()` returns one of these.  The client renders it through
`CompoundDisplay`.

### 5.7 `TypeRegistry<T>`

Maps string type names to concrete classes.  Used for polymorphic JSON
serialization (stat types, display types, game object types, document types).

```java
// Registration:
GameObject.REGISTRY.registerSubtype("aura", Aura.class);

// Lookup:
String typeName = GameObject.REGISTRY.getSubtype(aura.getClass());
Class<?> clazz = GameObject.REGISTRY.getSubclass("aura");
```

---

## 6. Server Lifecycle (`plugin`)

### 6.1 `SimulatorPlugin`

Abstract base extending `JavaPlugin`.  All concrete simulator plugins extend it.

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

    public final void onLoad() {
        // Disable time updates, set chunk light to 15,
        // spawn-protection=0, allow-flight=true
    }

    public final void onEnable() {
        init();
    }

    public final void onDisable() {
        for (AppModule module : modules) module.destroy();
    }
}
```

The `onLoad()` applies global Minecraft server settings.  `onEnable()` calls
`init()` where you register your `AppModule`s.  `onDisable()` tears down
modules in reverse.

### 6.2 `AppModule` / `SimulatorModule`

**`AppModule`** is the lifecycle contract:

```java
public interface AppModule {
    default void init() {}
    default void destroy() {}
}
```

**`SimulatorModule<T extends ConfigModule>`** is the composition root.  It is
abstract — implement it in your own project.

Constructor dependencies: `Plugin`, `ObjectMapper`, `ConfigModule`.

Fields exposed to subclasses:

```
messageService, permissionService, donateService, worldService,
fakeMiningService, resourcePackService, leaderboardService,
statService, gameObjectService, resourceService, auraService,
petService, lootBoxService, rebirthService, visualObjectService,
menuService, notificationService, settingsService,
playerStatisticsService,
inventoryMenu, lootBoxMenu, rebirthMenu, hudUpdater,
playerService, playerFactory, playerInitializer
```

Abstract methods you must implement:

```java
protected abstract SimulatorPlayerFactory<?> getPlayerFactory();
protected abstract SimulatorPlayerInitializer<?> getPlayerInitializer();
protected abstract SimulatorPlayerService<?> getPlayerService();
protected abstract void registerBeans();
```

Override hooks (all call `super` first or as needed):

```java
protected void registerEventListeners(PluginManager)     // Bukkit events
protected void registerMessageListeners(MessageService)  // message payloads
protected void registerCommands(IBukkitCommanderService)  // commands
```

`init()` flow:
1. Register GameObject subtypes (`GameResource`, `Aura`, `Pet`) in the global `REGISTRY`
2. Set up Core API services (IMapService, IInvoiceService, ICouponsService)
3. Create `MessageService`, `SimulatorWorldService`, `FakeMiningService`
4. Init Wada config with location provider
5. Create all domain services (player, resource, aura, pet, lootbox, rebirth, etc.)
6. Register configs and factories with `GameObjectService`
7. Create server-side menus (`InventoryMenu`, `LootBoxMenu`, `RebirthMenu`)
8. Start scheduled tasks (leaderboard, HUD updater)
9. Call `registerBeans()` for feature integration
10. Create player factory/initializer
11. Init realm (set status to `WAITING_FOR_PLAYERS`)
12. Register event listeners, message listeners, commands

### 6.3 `ConfigModule`

Abstract.  Implement it to provide configuration.

Constructor variants:
- `ConfigModule(ObjectMapper)` — reads env vars `CONFIG_GIT_TOKEN`, `CONFIG_GIT_URL`, `CONFIG_GIT_BRANCH`
- `ConfigModule(ObjectMapper, token, gitUrl, branch)` — explicit

`init()` flow:
1. Create `ConfigurationService` with Jackson and default format registry
2. Register `ClasspathConfigProvider` (reads from `config/` directory on classpath)
3. Register `GitConfigProvider` (reads from Git repo — overrides classpath)
4. Set profiles from `SimulatorPlugin.PROFILE`
5. Call `registerConfigs()` (override this)
6. `configService.reload()`

All built-in configs are registered in `registerConfigs()`:
`core.realm`, `simulator.database.mongo`, `simulator.permission`,
`simulator.player`, `simulator.donate`, `simulator.leaderboard`,
`simulator.world`, `simulator.resourcePack`, `simulator.lootBox`,
`simulator.stat`, `simulator.resource`, `simulator.aura`, `simulator.pet`,
`simulator.rebirth`, plus Wada config modules.

Register your own:

```java
@Override
protected void registerConfigs(ConfigurationService service) {
    super.registerConfigs(service);
    this.myConfig = service.registerConfig(MyConfig.class, "my.feature");
}
```

### 6.4 Player Lifecycle

When a player connects:

1. **`PlayerDataLoadEventListener`** fires (on `PlayerDataLoadEvent` from Core):
   - Loads `SimulatorPlayerDocument` from MongoDB via `IPlayerDataService`
   - Calls `document.read()` to produce a `SimulatorPlayer`
   - Attaches player via `player.setBungeePlayer(simulatorPlayer)`

2. **`SimulatorPlayerInitializer.initializeData()`**:
   - Sets inventory limits from `PlayerConfig`
   - Registers base stats from `StatConfig`
   - Gives initial resources from `PlayerConfig`
   - Normalizes all GameObjects in inventory (resolves display fields)
   - If player doesn't exist yet, `SimulatorPlayerFactory.initializeNewPlayer()` is called

3. **`SimulatorPlayerInitializer.initializePlayer()`** (on `PlayerJoinEvent`):
   - Sets health/food/gamemode
   - Teleports to starting world
   - Applies resource pack

4. **`SimulatorPlayerInitializer.initializeMods()`** (on `sim:mod-loaded` message):
   - Updates visual objects (auras, active pets)
   - Sends player settings to client

### 6.5 Registering Listeners and Commands

Override the protected hooks in your `SimulatorModule`:

```java
@Override
protected void registerEventListeners(PluginManager pluginManager) {
    super.registerEventListeners(pluginManager);
    pluginManager.registerEvents(new MyListener(myService), plugin);
}

@Override
protected void registerMessageListeners(MessageService messageService) {
    super.registerMessageListeners(messageService);
    messageService.registerListener(new MyPayloadListener(myService));
}

@Override
protected void registerCommands(IBukkitCommanderService commanderService) {
    super.registerCommands(commanderService);
    commanderService.registerCommand(new MyCommand(myService));
}
```

---

## 7. Client Lifecycle (`mod`)

### 7.1 `SimulatorMod`

Abstract base extending `JavaMod`.  Singleton pattern.

```java
public abstract class SimulatorMod extends JavaMod {
    private static SimulatorMod INSTANCE;
    public static <T extends SimulatorMod> T get() { return (T) INSTANCE; }

    public abstract String getBindCategory();
    protected void registerBeans() { /* built-in beans */ }
    protected void registerBinds() { /* built-in binds */ }
    public void init() { }  // after beans initialized, extension point
}
```

`onLoad()` flow:
1. Sets `INSTANCE`
2. Registers `destroyBeans()` as destroy callback
3. Calls `registerBinds()`

`asyncOnLoad()` flow:
1. Registers deserializers for `Stat`, `StatRange`, `Display`, `ItemDisplay`, `GameObject`, `LootBoxOption`
2. Calls `registerBeans()`, `initBeans()`, then `init()`
3. Reloads textures
4. Sends `sim:mod-loaded` message to server

### 7.2 Bean

Client-side lifecycle unit:

```java
public interface Bean {
    default void init() {}
    default void destroy() {}
}
```

Register beans in `registerBeans()`, access via `SimulatorMod.get().getBean(Class)`.

Built-in beans registered by `SimulatorMod.registerBeans()`:

| Bean | Purpose |
|------|---------|
| `TutorialService` | Tutorial sequence management |
| `VisualObjectService` | Client-side visual objects |
| `HudService` | HUD rendering |
| `NotificationService` | Notification display |
| `InventoryMenuManager` | Blocks vanilla inventory, opens custom menu |
| `LootBoxMenuManager` | Loot box opening UI |
| `RebirthMenuManager` | Rebirth menu |

### 7.3 KeyBinds

Define static fields in your mod class:

```java
public static KeyBind MY_BIND;

@Override
protected void registerBinds() {
    super.registerBinds();
    MY_BIND = KeyBind.of("Моя кнопка", Keyboard.KEY_R, () -> {
        // action
    });
}
```

Built-in binds: `E` = Inventory, `Q` = Location menu, `H` = Rebirth menu.

### 7.4 HUD & Notifications

**HUD**: `HudService` renders HUD elements.  The `HudService` on the server
sends HUD data via `sim:hud-update` every second.

**Notifications**: `NotificationService` displays `NotificationElement` popups.
Server sends `NotificationPayload` via message channel.

---

## 8. Client↔Server Messaging

Communication uses `MessageService` with typed payload DTOs and string channel
names (convention: `sim:*`).

### Channel Reference

| Channel | Direction | Payload | Purpose |
|---------|-----------|---------|---------|
| `sim:mod-loaded` | Client → Server | (empty) | Signals mod ready; server queues deferred messages |
| `sim:open-inv` | Server → Client | `OpenPlayerInventoryPayload` | Opens inventory menu |
| `sim:inv-items-req` | Client → Server | `RequestLoadItemsPayload` | Requests page items |
| `sim:inv-items-res` | Server → Client | `RequestLoadItemsPayload` | Response with items |
| `sim:inv-upd-item` | Client → Server | `SelectableItemUpdatePayload` | Select/lock update |
| `sim:inv-delete` | Client → Server | `DeleteItemsUpdatePayload` | Delete items |
| `sim:menu-error` | Server → Client | `ShowMenuErrorPayload` | Show error modal |
| `sim:donate-buy` | Client → Server | `BuyDonateProductPayload` | Purchase donate product |
| `sim:donate-req` | Client → Server | `RequestDonateProductPayload` | Request product info |
| `sim:lootbox-roll` | Client → Server | `RollLootBoxPayload` | Roll loot box |
| `sim:lootbox-ban` | Client → Server | `BanLootBoxRewardPayload` | Ban loot box reward |
| `sim:player-reborn` | Client → Server | `PlayerRebornPayload` | Rebirth action |
| `sim:player-settings-req` | Client → Server | `PlayerSettingsPayload` | Request settings |
| `sim:player-settings-upd` | Client → Server | `PlayerSettingsPayload` | Update settings |

### Payload DTO Convention

All payloads live in `commons`, use Lombok `@Data`, `@NoArgsConstructor`,
`@AllArgsConstructor` for serializer compatibility.

### Server Listener Pattern

```java
public class MyListener implements PayloadListener<MyPayload> {
    private final MyService service;

    @Handler
    public void handle(MessageContext context, MyPayload payload) {
        // process
        context.getResponse().sendJson("sim:response", new ResponsePayload(...));
    }
}
```

Register with `messageService.registerListener(new MyListener(service))`.

### Client Request Pattern

```java
MessageService.get().sendAndAwait(
    "sim:my-request",
    new MyRequestPayload(data),
    "sim:my-response",
    MyResponsePayload.class
).whenComplete((response, throwable) -> {
    if (throwable != null) { /* handle error */ }
    // use response
});
```

---

## 9. Inventory UI Framework

### 9.1 Overview

The inventory UI replaces the vanilla survival inventory with a custom menu
consisting of:

- **Left panel**: Player model + name
- **Right panel**: Active page content (scrollable grid, text, action buttons)
- **Side panel**: Page icons for navigation

### 9.2 `InventoryMenuManager` (Client Bean)

- Implements `Bean`
- Blocks `ScreenDisplay` for `InventorySurvivalScreen` (vanilla survival inventory)
- Opens `InventoryMenu` when it receives `sim:open-inv`
- `open(UUID playerId)` sends `/inventory` command to server

### 9.3 `InventoryMenu` (EngineX Screen)

Extends `AbstractMenu`.  Manages page layout and player model display.

```java
InventoryMenu menu = new InventoryMenu();
menu.setPlayer(playerId, playerName, gameProfile);
menu.addPage(new AuraPage(menu));
menu.addPage(new PetPage(menu));
menu.open();
```

### 9.4 `InventoryPage` (Abstract Page Base)

Extends `LoadingContainer`.  Each page has a `PageIconElement` for the sidebar.

### 9.5 `SelectablePage<T extends GameObject>` (Item Collection Page)

Abstract generic page for item grids with selection, locking, and deletion.

Key features:
- Lazy-loaded via `LazyVerticalScrollView` (sends `sim:inv-items-req` and awaits response)
- Selection (left click)
- Lock (CTRL + left click)
- Deletion marking (right click or shift + hover) with `ConfirmationModal`
- Sort hook: `sort(Collection<T>)` — default: selected first, then rarity desc
- Element factory: `createElement(T item)` — returns a `SelectableItemElement<T>`

```java
public class MyFeaturePage extends SelectablePage<MyFeature> {

    public MyFeaturePage(InventoryMenu menu) {
        super(menu, "my-feature", "Мои предметы");
        emptyTextElement.setValue("У вас нет предметов");
    }

    @Override
    protected SelectableItemElement<MyFeature> createElement(MyFeature item) {
        return new SelectableItemElement<>(this, item) {
            @Override
            public SelectableItemElement<MyFeature> setItem(MyFeature item) {
                setSelected(item.isSelected());
                setLocked(item.isLocked());
                return super.setItem(item);
            }
        };
    }

    @Override
    protected List<MyFeature> sort(Collection<MyFeature> items) {
        return items.stream()
                .sorted(Comparator.comparing(MyFeature::isSelected).reversed()
                        .thenComparing(Comparator.comparing(MyFeature::getRarity).reversed()))
                .collect(Collectors.toList());
    }
}
```

### 9.6 `SelectableItemElement<T extends GameObject>`

Displays an item via `CompoundDisplay` with rarity-based outline gradient.
Handles left/right/CTRL clicks for selection, deletion marking, and locking.

### 9.7 Reusable Elements

| Element | Location | Purpose |
|---------|----------|---------|
| `AbstractMenu` | `element/menu/` | Base EngineX screen class |
| `AbstractModal` | `element/menu/` | Modal overlay base |
| `MenuManager` | `element/menu/` | Singleton menu stack, error modal listener |
| `CompoundDisplay` | `element/` | Renders texture/item/model from `GameObject.getDisplay()` |
| `ConfirmationModal` | `element/confirmation/` | Yes/no confirmation dialog |
| `ErrorModal` | `element/error/` | Error display (from `ShowMenuErrorPayload`) |
| `Tooltip` | `element/tooltip/` | Item tooltip display |
| `Header` / `Footer` | `element/header/` | Menu header/footer with back button |
| `HasRarityElement` | `element/` | Rarity color mapping |
| `AttentionMark` | `element/attention/` | Attention marker |
| `ResourceElement` | `element/resource/` | Resource display |
| `LazyVerticalScroll` | `element/scroll/` | Lazy-loading scroll component |
| `InventoryModal` | `player/inventory/` | Lazy-loaded inventory item grid; items filtered server-side by `InventoryLoadStrategy` |
| `DonateModal` | `element/donate/` | Donate product display |
| `LoadingContainer` | `element/` | Loading state container |
| `Wrapper` | `element/` | Generic wrapper element |

---

## 10. Feature Walkthrough — Aura

### 10.1 Shared Domain (`aura:commons`)

`Aura.java` implements `IdentifiableGameObject`, `HasRarity`, `HasStats`.

```java
@Data
public class Aura implements IdentifiableGameObject, HasRarity, HasStats {
    public static final String TYPE = "aura";

    private UUID id;
    private String name, displayName, description;
    private Rarity rarity;
    private TextureDisplay textureDisplay;
    private Set<Stat> stats;
    private boolean selected;
    private boolean locked;
}
```

### 10.2 Server Config & Factory (`plugin/.../game/aura/`)

**`AuraDefinition`**: Implements `GameObjectDefinition<Aura>`, `HasRarityDefinition`.
Fields: name, displayName, description, `AuraTextureDisplay`, `Rarity`, `StatRangeSet`.

**`AuraConfig`**: `Set<AuraDefinition>`, implements `GameObjectConfig`.

**`AuraFactory`**: Implements `GameObjectFactory<AuraDefinition, Aura>`.
- `create()`: new `Aura` with random UUID, randomized stats, calls `normalize()`
- `normalize()`: copies display fields, resolves `AuraTexture` via Wada's `AuraTexture.getByName()`,
  sets `TextureDisplay` with resolved URL and hash

**`AuraService`**: Manages Wada aura visual (activate/deactivate on selection change).

### 10.3 Client Page (`aura:mod`)

`AuraPage extends SelectablePage<Aura>` with PAGE_ID = `"aura"`.  Sorts by
selected first, then rarity descending.

### 10.4 Inventory Flow

1. Client presses E → `InventoryMenuManager.open()` sends `/inventory`
2. Server `InventoryMenu` sends `sim:open-inv` with `OpenPlayerInventoryPayload`
3. `AuraPage.open()` sends `sim:inv-items-req` with offset 0
4. `RequestLoadItemsAuraPayloadListener` returns items from player inventory
5. Client renders items in the scrollable grid
6. Selection/lock → `SelectableItemUpdatePayload` via `sim:inv-upd-item`
7. `AuraSelectableItemUpdateListener` validates and applies changes
8. Delete → `DeleteItemsUpdatePayload` via `sim:inv-delete`

---

## 11. Feature Walkthrough — Pet

Same three-layer structure as aura, but with some differences:

### Shared Domain (`pet:commons`)

`Pet.java` implements `IdentifiableGameObject`, `HasRarity`, `HasStats`.
TYPE = `"pet"`.  Uses `ModelDisplay` instead of `TextureDisplay` for visuals.

### Server (`plugin/.../game/pet/`)

**`PetDefinition`**: Similar to `AuraDefinition` but with `ModelDisplay` field.

**`PetConfig`**: `Set<PetDefinition>` + `int maxActivePets`.

**`PetFactory`**: Creates `Pet` from definition.

**`PetService`** (server): Manages pet visual via DataWatcher.  `updatePets()`
sends an `NBTTagCompound` containing model data (path, texture, scale, animation)
over the `PET_DATA_WATCHER` parameter.

**`PetPlayer` interface**: `getActivePets()`, `setActivePetIds()`.

### Client (`pet:mod`)

**`PetPage extends SelectablePage<Pet>`**: Enables deletion and locking.

**`PetService`** (client): Implements `Bean`.  Creates `FakeEntityArmorStand`
entities that orbit the player.  Listens to DataWatcher `PET_PARAMETER` changes
via `EntityDataChange` event.  Handles hide settings (ALL/SELF/OTHER/NONE).

---

## 12. Creating a New Feature — Step-by-Step

This checklist shows how to add a new collectible feature (e.g. "Capes"):

### 12.1 `cape:commons` Module

1. Create module directory `cape/commons/` with `build.gradle.kts`
   depending on `:commons`
2. Add to `settings.gradle.kts`:
   ```kotlin
   include("cape:commons")
   project(":cape:commons").name = "cape-commons"
   ```
3. Create `Cape.java`:
   ```java
   @Data
   public class Cape implements IdentifiableGameObject, HasRarity, HasStats {
       public static final String TYPE = "cape";
       // id, name, displayName, description, rarity, TextureDisplay, stats, selected, locked
   }
   ```
4. Register type in the global `GameObject.REGISTRY` (server-side, in `SimulatorModule.init()`)
   and `GameObjectDocument.REGISTRY` (with a `CapeDocument`)
5. Register deserializer on client in `SimulatorMod.asyncOnLoad()`:
   ```java
   MessageUtils.registerDeserializer(Cape.REGISTRY);
   ```

### 12.2 `cape:plugin` Module (or inline in `plugin/`)

1. **Definition**: `CapeDefinition implements GameObjectDefinition<Cape>, HasRarityDefinition`
2. **Config**: `CapeConfig implements GameObjectConfig` with `Set<CapeDefinition>`
3. **Factory**: `CapeFactory implements GameObjectFactory<CapeDefinition, Cape>`
4. **Document**: `CapeDocument extends IdentifiableGameObjectDocument<Cape>` with write/bind
5. **Service**: `CapeService` — activate/deactivate cape visual via Wada
6. **Player interface**: `CapePlayer` — `getCapes()`, `getActiveCape()`, `setActiveCape()`
7. **Inventory listeners**: `CapeSelectableItemUpdateListener`, `RequestLoadItemsCapePayloadListener`
8. Register in `ConfigModule`: `service.registerConfig(CapeConfig.class, "simulator.cape")`
9. Register in `SimulatorModule.init()`:
   ```java
   gameObjectService.registerConfig(configModule.getCapeConfig());
   gameObjectService.registerFactory(new CapeFactory());
   ```
10. Add `CapePlayer` to `SimulatorPlayer` implements clause

### 12.3 `cape:mod` Module

1. Create `CapePage extends SelectablePage<Cape>` with PAGE_ID = `"cape"`
2. Add page to the menu in `InventoryMenuManager` or `InventoryMenu`
3. Register any client-side beans as needed

### 12.4 Config File

Create `config/simulator.cape.yml`:

```yaml
definitions:
  - name: "dragon_cape"
    displayName: "Плащ дракона"
    description: "Древний плащ, выкованный из чешуи дракона"
    textureDisplay:
      name: "dragon_cape"
      path: "textures/capes/dragon.png"
      hash: "abc123"
    rarity: LEGENDARY
    stats:
      count:
        min: 2
        max: 3
      stats:
        - type: flat
          name: "damage"
          value:
            min: 10
            max: 25
          minValue: 0
          maxValue: 100
        - type: percent
          name: "speed"
          value:
            min: 0.05
            max: 0.15
```

> `name` references a stat registered in `simulator.stat`. The stat's `displayName`
> and optional `textDisplay` are resolved from that config server-side, so ranges
> no longer repeat them.


---

## 13. Persistence

### Storage

MongoDB via `MongoModule` / `MongoConfig`.  Player data is loaded/saved through
Core's `IPlayerDataService`.

### Document Shape

```
SimulatorPlayerDocument<T>
├── id: UUID
├── purchasedDonate: Map<String, Integer>
├── statistics: Map<String, BigNumber>
├── resources: Set<GameResourceDocument>
├── lootBoxStore: PlayerLootBoxStoreDocument
├── settings: SimulatorPlayerSettingsDocument
└── inventory: SimulatorPlayerInventoryDocument
    └── items: Multimap<String, GameObjectDocument>  (polymorphic)
```

### Polymorphic GameObject Serialization

`GameObjectDocument` uses `@JsonTypeInfo` with a `"type"` property.  The
`GameObjectDocument.REGISTRY` maps type names to document classes:

| Type | Document Class |
|------|---------------|
| `resource` | `GameResourceDocument` |
| `aura` | `AuraDocument` |
| `pet` | `PetDocument` |

Conversion:

```java
// Runtime → Document
GameObjectDocument<Aura> doc = GameObjectDocument.from(aura);
// Document → Runtime
Aura aura = GameObjectDocument.to(doc);
```

### Player Document Read/Write

```java
// Save
simulatorPlayerDocument.write(player);

// Load
SimulatorPlayer player = simulatorPlayerDocument.read();
// After read: active aura/pet IDs are restored from selected flags
```

---

## 14. Configuration Files

Configs are loaded from two sources (classpath first, then Git overlay):

1. **Classpath**: `config/` directory in the plugin resources
2. **Git**: External Git repository (URL from `CONFIG_GIT_URL` env var)

Profile support via `SimulatorPlugin.PROFILE` env var (default `"dev"`).
Config resolution uses the profile to select profile-specific variants.

### Built-in Config Reference

| Config Key | Class | Purpose |
|-----------|-------|---------|
| `core.realm` | `RealmConfig` | Realm metadata, starting world |
| `simulator.database.mongo` | `MongoConfig` | MongoDB connection |
| `simulator.permission` | `PermissionConfig` | Permission group definitions |
| `simulator.player` | `PlayerConfig` | Player defaults, inventory limits, initial resources |
| `simulator.donate` | `DonateConfig` | Donate products and categories |
| `simulator.leaderboard` | `LeaderboardConfig` | Leaderboard definitions |
| `simulator.world` | `WorldConfig` | World definitions and locations; `virtualObjects` holds the world objects the config defines per world id (a `point`, `cube`, `sphere`, `cylinder` or `polygon`), which are registered in the map of their world when it is loaded |
| `simulator.resourcePack` | `ResourcePackConfig` | Resource pack URL, or `autoRpUrl` (`%commit%` = latest commit of `assetsGitBranch` in `assetsGitUrl`) when `url` is blank; `assetsCommitCount` (default `1`) latest commits are tried newest first, falling back to older ones when a pack fails to download |
| `simulator.lootBox` | `LootBoxConfig` | Loot box definitions |
| `simulator.stat` | `StatConfig` | Stat type definitions |
| `simulator.resource` | `GameResourceConfig` | Game resource definitions |
| `simulator.aura` | `AuraConfig` | Aura definitions |
| `simulator.pet` | `PetConfig` | Pet definitions |
| `simulator.rebirth` | `RebirthConfig` | Rebirth levels and requirements |

---

## 15. Best Practices & Anti-Patterns

### Do

- Use `ConfigSupplier<T>` + `onReload` for config that can change at runtime
- Extend `SelectablePage<T>` for item collection UI pages
- Put shared DTOs in `commons` with Lombok `@Data` + no-arg constructor
- Use constructor injection for services
- Keep services narrow with focused domain methods
- Use the three-layer split for new features
- Register polymorphic types in all relevant `TypeRegistry`s
- Normalize game objects from definitions on load (don't persist display URLs)
- Let the server validate selection, lock, and delete actions
- Use existing modal/error patterns for feedback
- Follow naming conventions (see below)

### Don't

- Cross the plugin/mod boundary with runtime-specific imports
- Use Java 25 features in Java 8 modules
- Cache config values permanently — use `ConfigSupplier` + `onReload`
- Duplicate page frameworks — extend `SelectablePage`
- Mutate authoritative game state on the client — send payloads
- Use global static state beyond `SimulatorPlugin`/`SimulatorMod` singletons
- Leave large commented-out listener blocks or placeholder method bodies
- Use map iteration iteration ordering unless using an ordered collection
- Silently ignore async failures — render fallback UI or log context

### Naming Conventions

| Pattern | Example |
|---------|---------|
| Config root | `*Config` — `AuraConfig` |
| Config definition | `*Definition` — `AuraDefinition` |
| Domain service | `*Service` — `AuraService` |
| Factory | `*Factory` — `AuraFactory` |
| Bukkit listener | `*Listener` — `PlayerJoinEventListener` |
| Command | `*Command` — `OpenInventoryCommand` |
| Message listener | `*PayloadListener` — `AuraSelectableItemUpdateListener` |
| Persistence shape | `*Document` — `AuraDocument` |
| Payload DTO | `*Payload` — `SelectableItemUpdatePayload` |
| Client menu | `*Menu` — `InventoryMenu` |
| Client page | `*Page` — `AuraPage` |
| Client element | `*Element` — `SelectableItemElement` |
| Client modal | `*Modal` — `ConfirmationModal` |
| Client HUD | `*Hud` — `MainHud` |
| Client bean | `*Bean` — `InventoryMenuManager` |
| Message channel | `sim:*` — `sim:open-inv` |
| Module names | `lower-case` — `aura:commons`, `pet:mod` |
| Packages | `dev.matswuuu.simulator.<domain>` |
