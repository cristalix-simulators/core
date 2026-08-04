# Fake Entity API

Client-side-only living mobs for Minecraft 1.12.2 (NMS `v1_12_R1` via `diamondpaper`). Entities are never registered with the server's entity list — they exist purely through packets sent to players, so you can render hundreds of mobs without spawning real Bukkit/NMS entities.

## Features

- Packet-only rendering via `PacketPlayOutSpawnEntityLiving` (spawn) and position/look/metadata/equipment/velocity/teleport update packets.
- Per-player tracking: spawn/despawn packets are sent automatically as players enter/leave the view distance.
- Async A* pathfinding with path smoothing, computed off the main server thread.
- 20 TPS tick controller on the main thread, with automatic activation range culling for large populations.
- Fluent builder and a small, self-contained API.

## Setup

The API is built as the `:plugin` Gradle module. Add it as a dependency from your plugin, and make sure `diamondpaper` is on the runtime classpath:

```kotlin
dependencies {
    implementation(project(":plugin"))
    implementation("gg.cristalix:diamondpaper:1.4.7")
}
```

The build targets Java 25.

## Initialisation

Initialise once in `onEnable` and shut down in `onDisable`:

```java
public class DemoPlugin extends JavaPlugin {

    private FakeEntityAPI api;

    @Override
    public void onEnable() {
        api = FakeEntityAPI.init(this);
    }

    @Override
    public void onDisable() {
        if (FakeEntityAPI.isInitialized()) {
            api.shutdown();
        }
    }
}
```

- `FakeEntityAPI.init(plugin)` registers the listeners and starts the tick loop. Calling it twice throws `IllegalStateException`.
- `FakeEntityAPI.getInstance()` returns the initialised instance; throws if not initialised.
- `FakeEntityAPI.isInitialized()` checks whether the API is active.
- Everything must be called from the main server thread.

## Creating entities

### With the builder

```java
import dev.matswuuu.fakeentity.entity.FakeEntityType;
import dev.matswuuu.fakeentity.entity.FakeLivingEntity;
import dev.matswuuu.fakeentity.entity.FakeMobBuilder;

FakeLivingEntity guard = new FakeMobBuilder()
        .type(EntityType.ZOMBIE)
        .location(location)
        .customName("Guard")
        .customNameVisible(true)
        .maxHealth(40.0F)
        .health(40.0F)
        .build(); // spawns automatically
```

| Method | Type | Default | Notes |
|---|---|---|---|
| `api` | `FakeEntityAPI` | current instance | optional override |
| `type` | `EntityType` | — | **required**, must be a living mob type |
| `location` | `Location` | — | **required** |
| `customName` | `String` | `null` | |
| `customNameVisible` | `boolean` | `false` | |
| `silent` | `boolean` | `false` | |
| `noGravity` | `boolean` | `false` | |
| `noAI` | `boolean` | `false` | sets the entity's no-AI metadata flag |
| `glowing` | `boolean` | `false` | |
| `invisible` | `boolean` | `false` | |
| `health` | `float` | `20.0` | |
| `maxHealth` | `float` | `20.0` | |
| `headYaw` | `float` | `0` | |
| `spawn` | `boolean` | `true` | pass `false` to build without spawning, then call `entity.spawn()` later |

The builder has no `speed` option — set it after building with `setSpeed(...)` or pass it to `moveTo(...)`.

### Programmatically

```java
SimpleFakeLivingEntity entity =
        new SimpleFakeLivingEntity(api, FakeEntityType.of(EntityType.ZOMBIE), location);
entity.spawn();
```

`FakeEntityType.of(EntityType)` resolves the type lazily from the NMS entity registry and throws `IllegalArgumentException` if the type has no living counterpart.

## Lifecycle

- `spawn()` — marks the entity spawned and registers it. The tracker then sends the spawn packet to every player in range (on the next tick).
- `despawn()` — hides the entity from all viewers by sending despawn packets; the entity stays registered and can be re-spawned.
- `remove()` — despaws if needed, permanently destroys the entity and releases its entity id.
- `teleport(Location)` — moves the entity and forces a `PacketPlayOutEntityTeleport` on the next tick.
- `setLocation(Location)` — updates position without forcing a teleport (used by movement).
- `getViewers()` — the players currently seeing the entity.

## Movement & pathfinding

```java
// Async A* pathfind to a target and walk at 4 blocks/second.
guard.moveTo(targetLocation, 4.0);

// Directly start walking a precomputed path.
guard.setPath(new Path(List.of(new PathPoint(0, 0, 0), new PathPoint(5, 0, 3))), 3.0);

// Stop moving.
guard.stopMoving();

// Check the navigator.
PathNavigator nav = guard.getNavigator();
boolean done = nav.isFinished();

// Set/read movement speed (blocks/second).
guard.setSpeed(5.0);

// Face a location.
guard.lookAt(interestingSpot);

// Head and pitch.
guard.setHeadYaw(45.0F);
guard.setPitch(-10.0F);

// One-off velocity impulse (blocks/second).
guard.setVelocity(new Vector(2.0, 1.5, 0.0));
```

Pathfinding runs on worker threads. Terrain around the start and target is snapshotted on the main thread before searching; missing chunks are treated as solid, so the search never blocks.

## Appearance & state

```java
guard.setCustomName("Guard");
guard.setCustomNameVisible(true);
guard.setSilent(true);
guard.setNoGravity(true);
guard.setNoAI(true);
guard.setGlowing(true);
guard.setInvisible(true);

guard.setMaxHealth(40.0F);
guard.setHealth(20.0F);

guard.setEquipment(EquipmentSlot.HAND, new ItemStack(Material.DIAMOND_SWORD));
guard.setEquipment(EquipmentSlot.HEAD, new ItemStack(Material.DIAMOND_HELMET));
```

## Per-player visibility

```java
// Only players with the given permission can see this entity.
guard.setVisibility(player -> player.hasPermission("guard.view"));
```

## Configuration

Tune the API after `init(...)`:

| Setter | Default | Description |
|---|---|---|
| `setViewDistance(double)` | `48.0` | distance in blocks at which players see fake entities |
| `setActivationRange(double)` | `48.0` | entities farther than this from every player are not simulated; `<= 0` always simulates |
| `setPathfindingBudgetPerTick(int)` | `64` | path searches started per tick |
| `setChunkSnapshotBudgetPerTick(int)` | `8` | chunk snapshots taken per tick |
| `setMaxPathfindingIterations(int)` | `20_000` | A* node expansion limit before giving up |
| `setPathfindingSearchRadius(int)` | `32` | block radius around start/target to snapshot for searching |
| `setTickDuration(double)` | `1.0 / 20.0` | seconds of movement simulated per tick |

## How ticking works

A `runTaskTimer` runs once per server tick (20 TPS) on the main thread and:

1. Flushes queued chunk snapshots (budgeted).
2. Drains finished pathfinding results and submits new searches (budgeted).
3. Recomputes visibility and sends spawn/despawn packets via the tracker.
4. Ticks each active entity and sends its update packets (teleport/relmove/look/head/metadata/equipment) to its viewers.

Activation is recomputed every tick from `activationRange` (entities near no player are skipped). Because the controller sets the active flag itself, a manual `setActive(...)` call is overwritten on the next tick.

## Example

```java
package com.example;

import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.fakeentity.entity.FakeLivingEntity;
import dev.matswuuu.fakeentity.entity.FakeMobBuilder;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.java.JavaPlugin;

public final class DemoPlugin extends JavaPlugin {

    private FakeEntityAPI api;

    @Override
    public void onEnable() {
        api = FakeEntityAPI.init(this);

        Location spawn = getWorlds().get(0).getSpawnLocation().clone();
        Location target = spawn.clone().add(10, 0, 0);

        FakeLivingEntity guard = new FakeMobBuilder()
                .type(EntityType.ZOMBIE)
                .location(spawn)
                .customName("Guard")
                .customNameVisible(true)
                .maxHealth(40.0F)
                .health(40.0F)
                .build();

        guard.moveTo(target, 4.0);
    }

    @Override
    public void onDisable() {
        if (FakeEntityAPI.isInitialized()) {
            api.shutdown();
        }
    }
}
```

## Limitations

- Minecraft 1.12.2 only (`diamondpaper` NMS `v1_12_R1`).
- Packets-out only: there is no interaction handling (`PacketPlayInUseEntity`) yet.
- Movement is navigator-driven: there is no gravity or physics simulation.
