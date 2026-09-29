package dev.matswuuu.simulator.world.command;

import dev.matswuuu.simulator.util.CommandUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldObject;
import dev.matswuuu.world.WorldPath;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.WorldSchematic;
import dev.matswuuu.world.zone.WorldZone;
import org.bukkit.Location;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Lists every map object registered under a given name, across one world or all of them.
 * <p>
 * The {@code tag} argument is optional and behaves as an exact match; omitting it matches any tag.
 * Two kinds of object can never carry a tag, so supplying one narrows the results to the kinds
 * that can: a path's tag is always {@code null}, and spawns and items are loaded without one.
 */
public class GetWorldPointsCommand extends BukkitCommand {

    private static final int MAX_LINES = 64;
    private static final Comparator<SimulatorWorld> WORLD_ORDER =
            Comparator.comparingInt(SimulatorWorld::getIndex).thenComparing(SimulatorWorld::getId);

    private final SimulatorWorldService worldService;
    private final StringArgument nameArgument = StringArgument.builder()
            .name("name")
            .required(true)
            .build();
    private final StringArgument tagArgument = StringArgument.builder()
            .name("tag")
            .required(false)
            .build();
    private final StringArgument worldArgument;

    public GetWorldPointsCommand(SimulatorWorldService worldService) {
        super("get-world-objects");
        this.worldService = worldService;
        this.worldArgument = StringArgument.builder()
                .name("world")
                .required(false)
                .tabCompleter((_, _) -> worldService.getWorlds().stream()
                        .map(SimulatorWorld::getId)
                        .toList())
                .build();

        setAliases(CommandUtils.getAllAliases("get-world-objects"));
        setArguments(nameArgument, tagArgument, worldArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String name = execution.getArgumentValue(nameArgument);
        String tag = execution.getArgumentValue(tagArgument);
        String world = execution.getArgumentValue(worldArgument);

        List<SimulatorWorld> worlds;
        if (world == null) {
            worlds = worldService.getWorlds().stream().sorted(WORLD_ORDER).toList();
        } else {
            Optional<SimulatorWorld> resolved = resolveWorld(world);
            if (resolved.isEmpty()) {
                execution.getSender().sendMessage("Unknown world: " + world);
                return;
            }
            worlds = List.of(resolved.get());
        }

        List<String> lines = new ArrayList<>();
        int found = 0;
        for (SimulatorWorld simulatorWorld : worlds) {
            List<Entry> entries = findObjects(simulatorWorld.getMap(), name, tag);
            if (entries.isEmpty()) {
                continue;
            }
            found += entries.size();
            lines.add("[%s] %s".formatted(simulatorWorld.getId(), simulatorWorld.getDisplayName()));
            entries.forEach(entry -> lines.add("  " + describe(entry)));
        }

        execution.getSender().sendMessage("Objects '%s' (%s) in %d world(s):".formatted(
                name, tag == null ? "any tag" : "tag " + tag, worlds.size()));
        int shown = Math.min(lines.size(), MAX_LINES);
        lines.subList(0, shown).forEach(execution.getSender()::sendMessage);
        if (lines.size() > shown) {
            execution.getSender().sendMessage("... and %d more line(s), narrow the query with a world or a tag."
                    .formatted(lines.size() - shown));
        }
        execution.getSender().sendMessage(found == 0 ? "No matching objects." : "Found %d object(s).".formatted(found));
    }

    /**
     * Tab completion is case-insensitive, so an exactly matching id is preferred but not required.
     */
    private Optional<SimulatorWorld> resolveWorld(String id) {
        Optional<SimulatorWorld> exact = worldService.getWorld(id);
        return exact.isPresent() ? exact : worldService.getWorlds().stream()
                .filter(candidate -> candidate.getId().equalsIgnoreCase(id))
                .sorted(WORLD_ORDER)
                .findFirst();
    }

    /**
     * A map object plus the kind of map it was loaded from, since points, spawns and items all
     * share the {@link WorldPoint} type and are otherwise indistinguishable.
     */
    private record Entry(String kind, WorldObject object) {
    }

    /**
     * Collects every object registered under {@code name}, grouped by kind: points, spawns, items,
     * zones, paths, then schematics.
     */
    private static List<Entry> findObjects(BaseWorld map, String name, String tag) {
        List<Entry> entries = new ArrayList<>();

        addPoints(entries, "point", map.getPoints(name), tag);
        addPoints(entries, "spawn", map.getSpawns(name), tag);
        addPoints(entries, "item", map.getItems(name), tag);

        map.findZones(name, tag).stream()
                .sorted(Comparator.comparing(WorldZone::getMinVector))
                .forEach(zone -> entries.add(new Entry("zone", zone)));
        // A path never carries a tag, so hasTag only lets it through when no tag was requested.
        map.getPath(name).filter(path -> path.hasTag(tag))
                .ifPresent(path -> entries.add(new Entry("path", path)));
        map.getSchematic(name).filter(schematic -> schematic.hasTag(tag))
                .ifPresent(schematic -> entries.add(new Entry("schematic", schematic)));

        return entries;
    }

    private static void addPoints(List<Entry> entries, String kind, List<WorldPoint> points, String tag) {
        points.stream()
                .filter(point -> point.hasTag(tag))
                .sorted(Comparator.comparing(WorldPoint::getPositionVector))
                .forEach(point -> entries.add(new Entry(kind, point)));
    }

    private static String describe(Entry entry) {
        WorldObject object = entry.object();
        if (object instanceof WorldPoint point) {
            return "%s %s at %s (tag=%s)".formatted(
                    entry.kind(), point.getName(), format(point.getLocation()), point.getTag());
        }
        // A schematic is a zone too, so it has to be matched before the generic zone branch.
        if (object instanceof WorldSchematic schematic) {
            return "schematic %s min=%s max=%s paste=%s (tag=%s)".formatted(schematic.getName(),
                    format(schematic.getMin()), format(schematic.getMax()),
                    format(schematic.getPasteCenter()), schematic.getTag());
        }
        if (object instanceof WorldZone zone) {
            return "zone %s min=%s max=%s (tag=%s)".formatted(zone.getName(),
                    format(zone.getMin()), format(zone.getMax()), zone.getTag());
        }
        if (object instanceof WorldPath path) {
            return "path %s start=%s end=%s (%d vertices, %s blocks)".formatted(path.getName(),
                    path.getStart().map(GetWorldPointsCommand::format).orElse("-"),
                    path.getEnd().map(GetWorldPointsCommand::format).orElse("-"),
                    path.getVertexVectors().size(), format(path.getLength()));
        }
        return "%s %s (cannot be rendered as %s)".formatted(
                entry.kind(), object.getName(), object.getClass().getName());
    }

    private static String format(Location location) {
        return String.format(Locale.ROOT, "%.1f, %.1f, %.1f", location.getX(), location.getY(), location.getZ());
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

}
