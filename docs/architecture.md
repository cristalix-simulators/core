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
3. A concrete server module extends `SimulatorModule`, provides a `EventPlayerFactory` and `EventPlayerInitializer`, and optionally overrides listener/message/command registration hooks.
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

`PlayerSettingsDocument` persists `SimulatorPlayerSettings`, including the visual
toggles `hideDecorativeBlocks`, `hideDecorativeNpc`, `disableNpcModel` and
`hideHints`, the `Hide` modes for auras and pets, and the speed multiplier.
`hideHints` is applied by the client `TutorialService` (server hints are kept and
re-shown when the toggle is turned off, local `TutorialSequence`s do not start) and
by `LocationRequirementStageHandler`, which withholds the Wada-drawn guide path
arrow, marker and waypoint arrow. The server reads the
document back into a fresh settings object on player load (`read`) and writes
runtime state back on save (`write`). `SimulatorPlayerSettings` is the shared
commons contract; the client edits it through the inventory `SettingsPage` and
pushes updates over `sim:upd-settings`, and the server broadcasts the installed
state back over `sim:ref-settings` so both sides stay in sync. Each setting that
needs an authoritative side effect is registered as an `UpdateSettingsHandler` in
`PlayerSettingsService` (decorative blocks, auras, pets, players, speed).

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

### Leaderboards

`LeaderboardService` owns no data source of its own. Every column of a leaderboard names a `LeaderboardDataProvider` by key in config, and the service resolves that provider per column, so adding a kind of column is a new provider plus a config key rather than a change to the service.

`LeaderboardDataProvider` (in `leaderboard/provider`) returns rows as `LeaderboardEntry` records of `(playerId, rank, cells)`. Besides `getKey()` it supplies three defaults: `supports(LeaderboardColumnDefinition)`, `getSupportedColumns(Leaderboard)` and the same `getSupportedColumns` from a bare column list, which is what lets row assembly ask a provider which columns it serves without holding a `Leaderboard` at all. `getSupportedColumns` is what keeps a provider's `cells` list and the service's row assembly describing the same columns in the same order, because a provider's cells are index-aligned to the columns it serves, not to all of them: a provider serving columns 0 and 2 returns two cells, and a provider serving two columns must therefore return two cells however uniform they look. Providers run off the main thread and may be called concurrently by several leaderboards at once, so they must not hold mutable per-leaderboard state.

The interface declares two `loadEntries` overloads because the two call sites genuinely differ. `loadEntries(Leaderboard)` is called only for the ranking column's provider: it is the one place that discovers who is on the board at all, so it takes no ids and the order in which it returns those entries is the rank order. `loadEntries(Leaderboard, Collection<UUID>)` is called for every other provider with the player set the ranking column already established, and it must key its result by player id rather than by position, because the providers resolve concurrently and in any order. Those entries take their rank from `Leaderboard#getPlayerRank` instead of rediscovering it.

Four providers ship built in, under keys `player_statistics`, `player`, `player_document` and `player_resource`:

- `PlayerStatisticsLeaderboardDataProvider` (`player_statistics`) serves every column backed by a player statistic. One `IPlayerStatisticService#requestRating` call covers all of its columns on a board, because the statistic document holds one map of criterion names to values per period, and the caller's criterion only decides which of those maps is read.
- `PlayerDisplayNameLeaderboardDataProvider` (`player`) serves the built-in display name column from permission contexts. It renders names and has no opinion on who is ahead of whom, so it cannot answer the ranking overload at all and throws `IllegalStateException` there. Failing loudly is the point: returning no rows would leave the board blank and read as "nobody has played yet", and returning rows in an arbitrary order would hand the board's row order to a column that cannot rank. `LeaderboardService` does not reject a `player` column marked `rank: true` at load time: the throw surfaces through the per-leaderboard containment below, so such a board logs the error and never renders.
- `PlayerLeaderboardDataProvider` (`player_document`) serves a dotted field path inside the player document. It takes `IPlayerDataService` rather than a collection name, and reads `getCollectionName()` from it, so a leaderboard cannot end up ranking a stale copy of the player documents. It ignores `period` entirely, because a statistic document is keyed by period and a player document has no period axis at all. Its ranking pass is one `find` over the player collection, restricted with `exists(path, true)` so players who have never held the value do not take a slot. A plain-number ranking column then asks Mongo for what Mongo is good at: one descending sort key on the path and a `limit` of `entriesLimit`, with ranks assigned over the surviving rows so an unnameable row leaves no hole in the sequence. A `bigNumber` ranking column instead sends no `FindOptions` at all and ranks in Java — see below — so the pass is `O(players holding the value)` rather than a bounded top-N.

  Two things about it are worth knowing before pointing a column at a path. `IDocument#get(String, Class)` is a top-level map lookup and does NOT walk a dotted key, so `get("rebirthStore.count", ...)` answers `null` for a value that is plainly there; the provider therefore walks the path segment by segment through `getDocument`, because a dotted read that silently yields null would render every nested column blank with nothing reporting it. And a *plain* column's ranking happens in Mongo over the raw stored value, so a path onto a string or an object is neither rejected nor caught: it orders by whatever Mongo compares those values as. That is also why `statistics` is refused outright rather than left to sort badly, though it is a routing decision rather than a limitation: `statistics.*` is a per-sub-server, per-period quantity and `player_statistics` is the provider that owns it. Use `player_statistics` for `statistics.*`.

  A `bigNumber` column names a `{mantissa, exponent}` object, which no single Mongo sort key can order. The natural answer is a compound key of `path.exponent` then `path.mantissa`, and it is correct in principle — `BigNumber`'s constructor normalises the pair into a mantissa of `[1, 10)`, so the exponent is the magnitude and an exponent gap outweighs any mantissa — but it cannot be relied on. `IDocument` stores its entries in a hash map, `MongoDatabase#toDocument` copies that map straight into the driver document, and the order the two keys reach Mongo in is therefore decided by how their names hash rather than by the order they were written in. That is deterministic rather than intermittent, and it is wrong for roughly half of all paths: those order by mantissa first, so `1E18` lands behind `9E17` while both numbers render perfectly. So a `bigNumber` ranking column is ranked in Java by `PlayerDocumentValues#rankByBigNumber` — `BigNumber#compareTo` reversed, stable, so `1E18` beats `9E17` and ties keep the order the documents arrived in — and never converted to a `double` to sort, which would collapse everything past `1.8e308` onto `Infinity` and order the richest players arbitrarily among themselves. The `entriesLimit` is applied after that ranking, because truncating first would spend the whole limit on whichever documents came back first and the real leaders would never be read. A row whose id cannot be recovered, and a row whose `BigNumber` is missing or malformed, is dropped: neither can be ranked, and the ranks are numbered 1..N over what survives so neither leaves a hole. `PlayerResourceLeaderboardDataProvider` has no addressable path at all and so ranks in Java for the same reason, through that same one implementation.

- `PlayerResourceLeaderboardDataProvider` (`player_resource`) serves a `GameResource` value addressed by resource NAME, such as `money`, through a `resource` field on the column. It exists because a resource has no fixed path to point at. `PlayerInventoryDocument#items` is a `Map<String, List<GameObjectDocument<?>>>`, every resource shares the single section that `SimulatorPlayerInventory#getSection` routes non-aura, non-pet types to, and `SimulatorPlayer#addResource` appends only when a resource is new, so an element's index is the order that individual player first obtained their resources: `inventory.items.other.0.value` reads a different resource for a different player. Mongo cannot sort an array by an element predicate either. The provider therefore scans each document's array for the element whose `name` matches, ranks in Java through the same `PlayerDocumentValues#rankByBigNumber` the `bigNumber` case uses, and only then applies `entriesLimit`, since truncating first would silently drop the real leaders. The price is that one refresh reads every player document holding any inventory item, which is the cost of naming a resource rather than indexing it, and the reason this is its own provider instead of a path syntax on `player_document`.

  Both unbounded passes (this one and the `bigNumber` case above) fetch through `PlayerDocumentQuery`, which projects each document down to `id` plus the paths the board reads (here, `inventory.items.other`). Core API's `FindOptions` has no projection, so the query goes through the driver behind `MongoDatabase#getDatabase()`, and each row is converted with `MongoDatabase#fromDocument` exactly as Core API's own `find` converts it. Any other database falls back to a whole-document `find`. Without the projection, every refresh held every player's whole document in memory several times over. In one production heap dump, two overlapping refreshes over 472 documents of about 1 MB each held 82% of the heap. Reading the array needs `get(SimulatorPlayerInventory.OTHER, List.class)`: `getDocument` answers `null` for an array, and the elements arrive as gson `LinkedTreeMap`s rather than `IDocument`s, so each is converted with `IDocument#createInstance().fromObject(...)`.

Config lives on `LeaderboardDefinition.columns`, a `List<LeaderboardColumnDefinition>` in board order. Each column declares `provider`, `format` (defaulting to `RAW_NUMBER`) and `rank`, plus whichever of `criterion`, `period`, `path`, `resource` and `bigNumber` its own provider needs: `criterion` and `period` for `player_statistics`, `path` (plus `bigNumber` when the stored value is a `BigNumber`) for `player_document`, `resource` for `player_resource`, none of them for `player`. `path` is deliberately not a reuse of `criterion`, because a criterion is the last segment of a Core API statistic key while a path is a route through a Mongo document, and the two would be indistinguishable on a column naming both. `bigNumber` is likewise explicit rather than sniffed: the provider only has the path when it builds its query, and cannot tell a `{mantissa, exponent}` object from a plain number without looking. `LeaderboardService` validates the resulting layout before the first board write:

- `criterion`, `statisticPeriod` and `format` moved from the leaderboard down onto the columns, because a board may now mix providers freely. The board no longer has a statistic period of its own either: it is the ranking column's `period`, spelled `period` per column.
- Exactly one column must set `rank: true`. Its `criterion` and `period` are what order the board, and its provider's entry order is the rank order.
- `columns.size()` must equal the board's own `board.getColumns().size()`. Wada serialises board rows flat and row-major with no per-row column count, so a row whose cell count disagrees with the board is never rejected server-side: it just shifts every later cell on the client, permanently, and nothing can detect it afterwards.
- Every `player_statistics` column must declare a `criterion` and must share the ranking column's `period`, because one statistics fetch returns the whole period map. A column on a different period would read a value that was never fetched.
- Every `player_document` column must declare a `path`, and no `player_document` path may sit inside `statistics`, which is a routing decision rather than a limitation.
- Every `player_resource` column must declare a `resource` name.

Those per-provider checks do not live in `LeaderboardService`. `LeaderboardDataProvider#validate(LeaderboardColumnDefinition, LeaderboardColumnDefinition)` is a default no-op, and each provider that needs configuration of its own overrides it: `PlayerStatisticsLeaderboardDataProvider` is what rejects a missing `criterion` and a `period` that disagrees with the ranking column's (including a ranking column that declares no period at all, which would otherwise pass by being null on both sides), and `PlayerLeaderboardDataProvider` is what rejects a missing `path` and any path inside `statistics`. `LeaderboardService#validateColumns` only checks what is provider-independent and calls `validate` for the rest, so the service never names a concrete provider key and a new provider is validated on registration rather than silently skipped. Bean-validation annotations are not used for this because whether `criterion`, `period`, `path` and `rank` are meaningful depends on the column's `provider`, and no annotation can see which provider a column names. `columns` itself is `@NotEmpty`, so a leaderboard that declares none fails at config load rather than at first use.

Because Jackson ignores the removed `criterion`, `statisticPeriod` and `format` keys, a config left in the old shape deserialises to a leaderboard with no columns at all and is rejected by that constraint. `SimulatorModule` also wraps the scheduled refresh in a try/catch, because `scheduleAtFixedRate` suppresses every later execution once one throws without reporting it: without that, a bad config would kill every leaderboard with no log line at all, and the task would stay dead.

`../configs/alien/leaderboard.yml` is still in the old shape, with top-level `criterion`, `statisticPeriod` and no `columns` at all, and has not been migrated. Do not read it as the current schema; the three keys have to be nested under the column that uses them.

Providers are registered through `LeaderboardService#registerDataProvider`, called from `SimulatorModule` immediately after the service is constructed, matching `SimulatorWorldService#registerEntityProvider`, `BattlePassMenu#registerTooltipProvider` and `LootBoxService#registerCurrencyAdapter`: the consumer owns the registry, the composition root fills it, and every provider is a plain constructor-injected object. Registration must complete before the first `updateLeaderboards`, which is why the configured leaderboards are built lazily on first use and the build method is `synchronized`: a build in the constructor would validate every column against an empty registry. `registerDataProvider` also rejects a duplicate key.

`IPlayerStatisticService` is constructed in `SimulatorModule` as `new MongoPlayerStatisticService(playerDataService)` and used from that one instance twice: registered with `coreApi.registerService(IPlayerStatisticService.class, ...)` and injected into `PlayerStatisticsLeaderboardDataProvider`. The sibling beeswarm simulator's `StatisticLeaderboardWriter` reads the service back out of `CoreApi` and pins that registration in its own tests, so constructing a second instance here would mean a second cache over the same documents. Keeping the construction in `SimulatorModule` also leaves `LeaderboardService` with no `CoreApi` contact at all, since its only constructor dependency is a `ConfigSupplier<LeaderboardConfig>`, which is what lets the providers be exercised without a server runtime.

Failures are contained at three levels. `LeaderboardService#loadEntries` wraps each provider's targeted load and answers an empty map for all three ways one can fail: a synchronous `RuntimeException`, an exceptionally completed future, and a `null` returned in place of a future. So a provider that fails blanks only its own columns instead of completing the whole update cycle exceptionally and leaving every other provider's cells unwritten. That is the same per-provider isolation `HudService#collect` applies, which treats a provider that answers `null` exactly as one that throws. `updateLeaderboards` then wraps each leaderboard in turn, so a board whose provider fails cannot abandon the remaining leaderboards in the pass, and the scheduled task in `SimulatorModule` wraps the pass, so it cannot abandon every later pass.

Refreshes run one at a time. `updateLeaderboards` queues each due leaderboard rather than starting it, and the next refresh starts only after the previous one has finished, board write included, whether it succeeded or failed. Each start is moved onto the module executor, because a refresh completes on the main thread. A leaderboard still queued or running from an earlier tick is not queued again, so the queue cannot grow when a refresh is slower than the scheduler period. A refresh that has not finished after two minutes is logged and skipped, so one hung query cannot stall every board behind it. The reason is memory: the unbounded ranking passes (`bigNumber`, `player_resource`) each read every matching player document, and running them at the same time stacks those results on the heap.

This is the house registry pattern rather than a leaderboard invention: a `<Capability>Provider` interface named for the capability, `<ConcreteThing>Provider` implementations, a self-scoping `supports(...)` default wherever type or key matching is needed, a `register<Role>Provider(...)` method on the consumer called from `SimulatorModule`, and resolution through a `Set` or `Map` the consumer holds itself. New consumers should follow it rather than introduce a registry shape of their own.

### OpenStat

`SimulatorModule` registers Core API's `OpenStatService` as `IOpenStatService` when the `PROJECT_KEY` and `GAME_ID` environment variables are set (`SEASON_KEY` is optional and defaults to `default`). When they are missing, the integration is skipped and `openStatStatisticsService` stays `null`. Credentials are read once at startup and do not reload.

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

Tests do exist, in `commons`, `mod`, `plugin`, and `queue-plugin`, on JUnit Jupiter (`org.junit.jupiter:junit-jupiter` with `useJUnitPlatform()`). There is no mocking library: dependencies are hand-written stubs and fixture classes, kept out of JUnit discovery where their mere reflection would resolve a type nothing on the test classpath supplies. Where a class cannot be exercised at all because Bukkit, Core API, or Wada sit on its path, the test asserts over the sources or shipped config as text instead. `QueueModuleInitOrderTest` reads `QueueModule.java`, and `QueueWorldDragonFightTest` reads the packaged `paper.yml`.

Recommended testing direction that matches the architecture:

- Unit test pure `commons` logic first: stat ranges, rarity/stat formatting, `TypeRegistry`, random range behavior, and DTO serialization shape.
- Unit test server services that can be isolated from Bukkit/Core APIs: `GameObjectService`, definition/factory normalization, config reload callbacks, and persistence document read/write behavior.
- Keep Bukkit, Core API, Wada, and EngineX integration behind thin services so they can be smoke-tested or manually tested without requiring every unit test to boot a server/client runtime. `LeaderboardService` is the current example: it holds no `CoreApi` reference, so a board can be assembled over hand-written providers with no server runtime at all.
- For messaging, test payload construction and handler behavior separately from transport where possible.
- For UI pages, prefer small tests for sorting/data-state methods if a client test harness is unavailable; otherwise rely on manual EngineX verification.

A behavioral change that no test covers should still at least compile the affected module and carry a manual verification note.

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
