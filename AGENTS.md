# Repository Guidance

This is a multi-module Cristalix simulator foundation. Keep changes aligned with the existing plugin/mod/commons split.

## Architecture Rules

- `commons` and `*:commons` are shared Java 8 contract modules. Keep them free of Bukkit, Core API, EngineX, Wada, persistence, and server/client runtime code.
- `plugin` and `*:plugin` are server-side Java 25 modules. Put Bukkit/Core integrations, config, persistence documents, commands, message listeners, and authoritative game state here.
- `mod` and `*:mod` are client-side Java 8 EngineX modules. Put UI screens/elements, keybinds, HUDs, notifications, and client message requests here.
- Feature modules should mirror the existing `aura`/`pet` shape: shared domain in `feature:commons`, server behavior in `feature:plugin`, client pages in `feature:mod`.
- Do not introduce dependencies from plugin modules to mod modules, or from mod modules to plugin modules.

## Implementation Style

- Use constructor dependencies for services; there is no DI container.
- Register server lifecycle work through `SimulatorPlugin`, `AppModule`, and `SimulatorModule` hooks.
- Register client lifecycle work through `SimulatorMod` and `Bean`.
- Use `ConfigSupplier<T>` when config can reload; register derived state with `onReload`.
- Use `GameObjectDefinition`, `GameObjectFactory`, and `GameObjectService` for configured collectible/game objects.
- Use existing inventory abstractions (`InventoryMenu`, `InventoryPage`, `SelectablePage`, `SelectableItemElement`) for feature inventory UI.
- Put cross-boundary message payload DTOs in `commons`, with serializer-friendly constructors and Lombok data accessors as the current code does.
- Keep Java 25 syntax out of Java 8 modules.
- Use Lombok `@Slf4j` annotation for logging; do not create loggers manually.
- Write log messages in format `message. arg1={}, arg2={}, camelCase={}` — sentence with period, then dot-separated key-value args with camelCase keys.

## Wire DTOs: `@SerializedName`

The plugin writes messages with Jackson, and the mod reads them with Gson. Every class that crosses the plugin ↔ mod boundary must annotate **each instance field** with Gson's `@SerializedName("<fieldName>")`, where the value is exactly the Java field name. This keeps the JSON names stable when a game mod is shrunk or obfuscated. Downstream simulators extend these classes, so the base classes here must be annotated too.

- **Which classes:** every `*Payload`, plus every class reachable from one: nested and inner classes, element types of collections and maps, and building blocks such as `ModelDisplay`, `TextureDisplay`, `Stat`, `StatRange`, `IntRange`, and `BigNumber` (the mod reads its `mantissa`/`exponent` fields).
- **Inheritance counts:** a field typed with a supertype (`GameObject`, `VisualObjectData`, `HintData`, `Display`, `ItemDisplay`, `Stat`, `StatRange`, `LootBoxOption`, `WorldEntity`, `List<? extends GameObject>`, etc.) can carry any implementation. So annotate every subclass or implementation, especially anything registered in a `TypeRegistry`. Annotate a field in the class that declares it, including `protected` fields of abstract bases like `StatRange`.
- **Which fields:** `private` and `protected` instance fields. Skip `static` fields, `transient` fields, and fields of `@UtilityClass` classes. Skip helpers that are never sent, such as `TypeRegistry`, `CooldownUtils`, `NumberUtils`, and `WeightedRandomPicker`.
- **Enums:** annotate each constant of a sent enum with its own name, e.g. `@SerializedName("COMMON") COMMON(...)`. Fields stored on enum constants (`Rarity.textColor`, …) are not serialized and are not annotated.
- **Mod-only classes** that are read from server JSON need it as well (e.g. `mod`'s `UpdateHudPayload`, `ClientItemDisplay`).
- **Placement:** put the annotation directly above the field, after other annotations (`@NotNull`, …) and below any Javadoc.
- **Never use a value different from the field name.** Jackson ignores `@SerializedName`, so a different name would break the plugin ↔ mod contract.
- `commons`, `aura:commons`, and `pet:commons` declare `compileOnly("com.google.code.gson:gson:2.14.0")`. Keep it `compileOnly`, so the published artifacts stay Gson-free; the client supplies Gson at runtime. `tower-payload` is server ↔ service only and is exempt.

## Naming

- `*Config` for config roots.
- `*Definition` for configured game object definitions.
- `*Service` for domain/integration services.
- `*Listener` for Bukkit or message listeners.
- `*Command` for commands.
- `*Document` for persistence shapes.
- `*Factory` for object factories.
- `*Payload` for message DTOs.
- `*Menu`, `*Page`, `*Element`, `*Modal`, and `*Hud` for client UI classes.

## Anti-Patterns

- Do not move runtime-specific code into shared modules.
- Do not make the client UI authoritative for game state.
- Do not duplicate inventory/menu frameworks for feature pages.
- Do not permanently cache reloadable config values.
- Do not leave large commented-out listener blocks or placeholder methods as finished behavior.
- Do not add broad global static state beyond existing lifecycle singletons unless required by the runtime API.

See `docs/architecture.md` for the full architecture report.
