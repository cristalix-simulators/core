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

## Testing And Verification

There are currently no repository tests under `src/test`.

Do not compile, run tests, or run other build verification commands after writing code or documentation unless the user explicitly asks for that verification. If verification is skipped because of this rule, say so in the final response.

Suggested test targets when adding coverage:

- Pure `commons` logic such as stat ranges, random ranges, `TypeRegistry`, and DTO serialization.
- Isolated server services such as `GameObjectService`, config reload handling, and persistence document conversion.
- Message handlers separately from the transport layer.

## Anti-Patterns

- Do not move runtime-specific code into shared modules.
- Do not make the client UI authoritative for game state.
- Do not duplicate inventory/menu frameworks for feature pages.
- Do not permanently cache reloadable config values.
- Do not leave large commented-out listener blocks or placeholder methods as finished behavior.
- Do not add broad global static state beyond existing lifecycle singletons unless required by the runtime API.

See `docs/architecture.md` for the full architecture report.
