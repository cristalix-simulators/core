# Simulator Core Architecture

This repository is a Cristalix simulator foundation split across server-side Bukkit plugin modules, client-side EngineX mod modules, and shared domain/DTO modules. The codebase is small but intentionally layered: server modules own persistence, config, commands, Bukkit/Core API integration, and authoritative game state; client modules own screens, HUDs, keybinds, and local UI state; commons modules define the types and payloads that both sides exchange.

## High-Level Architecture

The root Gradle project `simulator-core` includes these modules:

- `commons`: shared Java 8 domain model, visual descriptors, stat/range model, rarity model, notifications, and message payload DTOs.
- `plugin`: server-side Java 25 Bukkit plugin core. It wires Cristalix Core services, Wada, configuration, player data loading, leaderboards, permissions, donate services, worlds, commands, and server-to-client inventory opening.
- `mod`: client-side Java 8 EngineX mod core. It wires local beans, keybinds, HUDs, notifications, and the inventory UI.
- `aura:commons`: shared aura domain type.
- `aura:plugin`: server-side aura config, factory, persistence document, service, and inventory update listener.
- `aura:mod`: client-side aura inventory page.
- `pet:commons`: shared pet domain type.
- `pet:plugin`: server-side pet inventory update listener base.
- `pet:mod`: client-side pet inventory page.

The expected runtime flow is:

1. A concrete plugin extends `SimulatorPlugin` and registers app modules in `init()`.
2. `SimulatorPlugin` applies global Minecraft server setup in `onLoad()`, calls the concrete plugin `init()` in `onEnable()`, and destroys registered modules in `onDisable()`.
3. A concrete server module extends `SimulatorModule`, provides a `SimulatorPlayerFactory` and `SimulatorPlayerInitializer`, and optionally overrides listener/message/command registration hooks.
4. `SimulatorModule.init()` registers Core services, builds `MessageService`, initializes Wada config, creates service objects, starts leaderboard scheduling, creates the server-side inventory menu bridge, initializes realm metadata, then registers Bukkit listeners and commands.
5. A concrete mod extends `SimulatorMod`, defines bind categories, and can override bean/keybind registration.
6. `SimulatorMod` stores a static instance, registers keybinds during `onLoad()`, then registers and initializes local `Bean` instances during `asyncOnLoad()`.
7. Server and client communicate through `dev.matswuuu.message.MessageService` channels and shared payload DTOs from `commons`.

## Module Boundaries

### `commons`

`commons` is the stable shared contract layer. It should stay Java 8 compatible and avoid direct Bukkit, EngineX, Wada, or persistence dependencies.

Typical contents:

- Domain interfaces: `GameObject`, `IdentifiableGameObject`, `GameObjectDefinition`.
- Cross-cutting traits: `HasRarity`, `HasRarityDefinition`, `HasStats`, `StatHolder`.
- Value objects: stat classes, stat ranges, `Rarity`, random ranges, display descriptors.
- Transport payloads: `OpenPlayerInventoryPayload`, `RequestLoadItemsPayload`, `SelectableItemUpdatePayload`, `DeleteItemsUpdatePayload`.
- Utility abstractions such as `TypeRegistry`.

Shared DTOs use Lombok `@Data`, `@NoArgsConstructor`, and `@AllArgsConstructor` when serialization needs no-arg construction.

### `plugin`

`plugin` is the server runtime and integration layer. It targets Java 25 and may use Bukkit, Cristalix Core, Wada, Jackson, config providers, virtual threads, and server persistence APIs.

Responsibilities:

- Plugin/module lifecycle: `SimulatorPlugin`, `AppModule`, `SimulatorModule`.
- Config loading and reload handling: `ConfigModule`.
- Object factories and game object normalization: `GameObjectService`, `GameObjectFactory`, `GameObjectConfig`.
- Player data load/save shape: `SimulatorPlayer`, `SimulatorPlayerDocument`, factory/initializer abstractions.
- Core integrations: permissions, donate, leaderboards, worlds, realm metadata, Mongo, commands.
- Server-side message listeners and payload handlers.
- Sending client UI open/update messages.

Do not put EngineX UI code or client-only types in this module.

### `mod`

`mod` is the client runtime and UI layer. It targets Java 8 and may use EngineX and client APIs.

Responsibilities:

- Mod lifecycle and local dependency registry: `SimulatorMod`, `Bean`.
- Keybind registration.
- Inventory screen and reusable UI elements.
- HUD and notification rendering.
- Client-side message listeners and message requests back to the server.

Do not put Bukkit/Core server logic, database access, or authoritative game mutation here.

### Feature Modules

Feature modules follow the same three-way split:

- `feature:commons`: shared feature domain object.
- `feature:plugin`: server config, factories, persistence, state mutation, message listeners.
- `feature:mod`: feature-specific pages/elements.

Current examples are `aura` and `pet`. Aura is more developed than pet: it has shared `Aura`, server `AuraDefinition`, `AuraFactory`, `AuraDocument`, `AuraService`, an inventory update listener, and client `AuraPage`.

## Dependency Flow

Preferred dependency direction:

```text
commons
  ^
  |
plugin core  <---- feature plugin modules

commons
  ^
  |
mod core     <---- feature mod modules

feature commons <---- feature plugin modules
feature commons <---- feature mod modules
```

Actual Gradle edges:

- `plugin` has `api(project(":commons"))` and currently exposes feature plugin modules through `api(project(":pet:pet-plugin"))` and `api(project(":aura:aura-plugin"))`.
- `mod` has `api(project(":commons"))`.
- `aura:plugin` depends on `plugin` and exposes `aura:commons`.
- `aura:mod` depends on `commons`, `mod`, `aura:commons`, and EngineX.
- `pet:plugin` depends on `plugin` and `pet:commons`.
- `pet:mod` depends on `commons`, `mod`, `pet:commons`, and EngineX.

Architectural rule of thumb:

- Shared contracts flow up from `commons`.
- Runtime-specific behavior stays in `plugin` or `mod`.
- Feature commons should not know about feature plugin/mod modules.
- Feature plugin modules should not depend on client mod modules.
- Feature mod modules should not depend on server plugin modules.

## Service Boundaries

### Lifecycle Services

- `AppModule` is the server module lifecycle contract with `init()` and `destroy()`.
- `SimulatorPlugin` owns module registration and module destruction.
- `SimulatorModule` owns server service composition and provides override hooks for feature modules.
- `Bean` is the client lifecycle contract.
- `SimulatorMod` owns client bean registration, initialization, destruction, and keybind setup.

### Configuration

`ConfigModule` owns configuration bootstrap. It creates `ConfigurationService`, registers classpath and Git providers, applies `SimulatorPlugin.PROFILE`, registers typed `ConfigSupplier<T>` instances, registers Wada config, and reloads.

Feature or service code should consume `ConfigSupplier<T>` instead of caching raw config objects when reload behavior matters. Services that maintain derived state should use `onReload`, as `GameObjectService`, `LeaderboardService`, and `RealmInitializer` do.

### Game Objects

`GameObjectService` centralizes definition registration and object creation:

- `GameObjectConfig` exposes configured `GameObjectDefinition<?>` collections.
- `GameObjectFactory<P,T>` creates and normalizes runtime objects from definitions.
- Definitions are indexed by unique `name`.
- Factories are indexed by supported definition type.

This pattern is used by aura creation and should be reused for future collectible/equippable feature types.

### Player Model and Persistence

`SimulatorPlayer` is the server-side in-memory player model. It is attached to the Bukkit player through `player.setBungeePlayer(simulatorPlayer)` during `PlayerDataLoadEventListener`.

`SimulatorPlayerDocument<T>` is the persistence shape. It converts persisted document data into the runtime player model and writes runtime state back into document fields. Feature-specific persistent subdocuments, such as `AuraDocument`, should live in the relevant feature plugin module when they are server persistence details.

### Messaging

Client/server communication uses message channels with shared payloads:

- Server opens inventory through `sim:open-inv` with `OpenPlayerInventoryPayload`.
- Client requests item pages through `sim:inv-items-req` and awaits `sim:inv-items-res` using `RequestLoadItemsPayload`.
- Client sends selection/lock updates through `sim:inv-upd-item` with `SelectableItemUpdatePayload`.
- Client sends delete requests through `sim:inv-delete` with `DeleteItemsUpdatePayload`.

Keep channel names stable and centralized by convention. Payload classes belong in `commons` when both sides use them.

### Client UI

The inventory UI is centered around:

- `InventoryMenuManager`: client bean that blocks the vanilla survival inventory, receives `sim:open-inv`, and opens or updates the active `InventoryMenu`.
- `InventoryMenu`: EngineX screen with left player preview, right page content, page icons, and modal support from `AbstractMenu`.
- `InventoryPage`: base page type with loading behavior.
- `SelectablePage<T extends GameObject>`: shared selectable item page with lazy loading, sorting hook, selection locking, deletion marking, and message sends.
- `SelectableItemElement`, `PageIconElement`, and reusable element classes under `mod/src/main/java/dev/matswuuu/simulator/element`.

Feature pages should extend the existing page abstractions instead of creating standalone screen systems.

## Coding Patterns

- Constructors are used for required dependencies. There is no DI container; module classes instantiate services directly.
- Server modules expose protected hook methods such as `registerEventListeners`, `registerMessageListeners`, and `registerCommands`.
- Client modules use a simple class-keyed bean map and `SimulatorMod.get().getBean(...)`.
- DTOs and data definitions commonly use Lombok `@Data`.
- Payload DTOs include no-arg constructors for serializer compatibility.
- Services are generally concrete classes with small public APIs.
- Game object creation uses generic factories and definition normalization.
- UI code uses EngineX fluent setters and explicit element composition.
- Client pages use lazy loading and asynchronous message responses.
- Server listeners implement Bukkit `Listener` or message `PayloadListener<T>`.
- Java 25-only features appear in server code, such as records, `var`, `String.formatted`, and virtual threads. Do not use these in Java 8 modules.

## Naming Conventions

- Module names are lower-case Gradle paths: `commons`, `plugin`, `mod`, `aura:commons`, `aura:plugin`, `aura:mod`.
- Packages follow `dev.matswuuu.simulator.<domain>`.
- Config classes end in `Config`; configured item definitions end in `Definition`.
- Runtime services end in `Service`.
- Bukkit event handlers end in `Listener`.
- Commands end in `Command`.
- Persistence shapes end in `Document`.
- Factories end in `Factory`.
- Client UI classes use domain names plus `Menu`, `Page`, `Element`, `Modal`, or `Hud`.
- Message payloads end in `Payload`.
- Shared interfaces are descriptive capability names: `GameObject`, `HasStats`, `HasRarity`, `IdentifiableGameObject`.
- Message channels currently use the `sim:*` prefix.

## Testing Patterns

There are currently no `src/test` files in the repository. No established test framework, fixture pattern, or CI test convention is visible in this checkout.

Recommended testing direction that matches the architecture:

- Unit test pure `commons` logic first: stat ranges, rarity/stat formatting, `TypeRegistry`, random range behavior, and DTO serialization shape.
- Unit test server services that can be isolated from Bukkit/Core APIs: `GameObjectService`, definition/factory normalization, config reload callbacks, and persistence document read/write behavior.
- Keep Bukkit, Core API, Wada, and EngineX integration behind thin services so they can be smoke-tested or manually tested without requiring every unit test to boot a server/client runtime.
- For messaging, test payload construction and handler behavior separately from transport where possible.
- For UI pages, prefer small tests for sorting/data-state methods if a client test harness is unavailable; otherwise rely on manual EngineX verification.

Until tests exist, every behavioral change should at least compile the affected module and include a manual verification note.

## Anti-Patterns To Avoid

- Do not cross the plugin/mod boundary with runtime-specific imports. Server code should not import EngineX/client APIs; client code should not import Bukkit/Core server APIs.
- Do not place server-only persistence documents or service implementations in `commons`.
- Do not use Java 25 language/API features in Java 8 modules (`commons`, `mod`, `aura:commons`, `aura:mod`, `pet:commons`, `pet:mod`).
- Do not duplicate inventory screen frameworks for feature pages; extend `InventoryPage` or `SelectablePage`.
- Do not hard-code feature behavior in generic core classes when a feature module hook or service can own it.
- Do not mutate client UI as the source of truth for game state. Send payloads and let the server own authoritative state.
- Do not cache config values permanently when the service expects live reloads. Prefer `ConfigSupplier<T>` and `onReload`.
- Do not leave large commented-out listener blocks or placeholder service methods as production behavior. The current code has several placeholders; new work should either implement or remove dead paths.
- Do not silently ignore asynchronous failures. Client code should render fallback UI; server code should log enough context and fail safely.
- Do not add global static state beyond the existing lifecycle singletons unless the runtime API requires it.
- Do not depend on map iteration ordering unless using an ordered collection explicitly.

## Common Abstractions

- `AppModule`: server-side lifecycle unit.
- `Bean`: client-side lifecycle unit.
- `SimulatorPlugin`: abstract plugin base and server module owner.
- `SimulatorModule`: abstract server composition root.
- `SimulatorMod`: abstract client composition root.
- `ConfigSupplier<T>`: reloadable typed config handle.
- `GameObject`: shared client-visible domain object contract.
- `GameObjectDefinition<T>`: named config definition for a game object.
- `GameObjectFactory<P,T>`: creates/normalizes runtime objects from definitions.
- `GameObjectService`: registry for definitions and factories.
- `TypeRegistry<T>`: maps serialized type names to concrete classes.
- `SimulatorPlayer`: in-memory server player model.
- `SimulatorPlayerDocument<T>`: persisted server player document model.
- `InventoryPage` and `SelectablePage<T>`: reusable client inventory page bases.
- `PayloadListener<T>` and shared `*Payload` classes: typed messaging boundary.

## Preferred Implementation Style

When adding a feature, keep the same three-part structure:

1. Put shared serializable domain types and payloads in `commons` or `feature:commons`.
2. Put server config, factories, persistence, command/listener logic, and authoritative state changes in `plugin` or `feature:plugin`.
3. Put EngineX pages/elements, keybind behavior, and local display state in `mod` or `feature:mod`.

For new game object types:

1. Define the shared runtime object implementing `GameObject` or `IdentifiableGameObject`.
2. Define a server-side `Definition` implementing `GameObjectDefinition<T>`.
3. Define a `Factory` implementing `GameObjectFactory<Definition,T>`.
4. Register the factory and config with `GameObjectService`.
5. Normalize transient display/config fields from definitions rather than persisting them.
6. Use shared payloads for client rendering and server updates.

For new inventory pages:

1. Extend `InventoryPage` for static pages or `SelectablePage<T>` for item collections.
2. Keep page identity in a stable `pageId`.
3. Use shared payload DTOs or add new ones under `commons`.
4. Let the server validate selection, lock, and delete actions.
5. Use existing mod elements and modal/error patterns.

For new services:

- Prefer constructor-injected required dependencies.
- Keep Cristalix/Bukkit/Wada APIs at the service edge.
- Use `ConfigSupplier<T>` for reloadable config.
- Provide narrow public methods that describe domain actions.
- Register lifecycle work in module hooks, not static initializers.

For documentation and maintenance:

- Keep module boundary decisions explicit in PRs.
- Mention whether a change affects plugin runtime, mod runtime, shared contracts, or feature modules.
- Compile affected modules after changes, especially when touching shared contracts.
