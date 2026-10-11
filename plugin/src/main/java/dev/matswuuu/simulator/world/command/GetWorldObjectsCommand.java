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
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.BooleanArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.sender.BukkitCommandSender;
import ru.cristalix.core.math.V3;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Lists the map objects of the loaded worlds, either printed to the sender or uploaded to a paste
 * service and replied as a link, so that a listing too large for chat can still be shared.
 * <p>
 * Every filter is optional. An absent filter, or the literal {@code "null"}, means "no filter";
 * omitting all three covers every object of every loaded world.
 * <p>
 * Chat output is capped at {@value #MAX_LINES} lines to avoid flooding. A pasted listing is not
 * capped, except by {@value #MAX_CONTENT_CHARS} characters. The upload runs on a virtual thread
 * because the listing is built on the calling thread but the HTTP round trip must not block the
 * server. tmpfiles.org caps retention at two days, so a link is not a permanent record, and it is
 * a link to the file's landing page rather than to the text itself.
 */
@Slf4j
public class GetWorldObjectsCommand extends BukkitCommand {

    private static final int MAX_LINES = 64;
    private static final int MAX_CONTENT_CHARS = 400_000;

    private static final URI UPLOAD_URI = URI.create("https://tmpfiles.org/api/v1/upload");
    private static final String FILE_NAME = "world-points.txt";
    /** tmpfiles.org retention in seconds; 172800 is its maximum, its default is one hour. */
    private static final int EXPIRE_SECONDS = 172_800;
    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final TypeReference<Map<String, Object>> RESPONSE_TYPE = new TypeReference<>() {
    };

    private static final String NULL_LITERAL = "null";
    /**
     * Publishing a listing is a separate grant from reading one, so it keeps its own node: reading
     * map data in chat must not imply putting it on a publicly reachable URL.
     */
    private static final String PASTE_PERMISSION = "simulator.paste-world-points";
    private static final Comparator<SimulatorWorld> WORLD_ORDER =
            Comparator.comparingInt(SimulatorWorld::getIndex).thenComparing(SimulatorWorld::getId);

    private final SimulatorWorldService worldService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final StringArgument nameArgument = StringArgument.builder()
            .name("name")
            .required(false)
            .build();
    private final StringArgument tagArgument = StringArgument.builder()
            .name("tag")
            .required(false)
            .build();
    private final StringArgument worldArgument;
    private final BooleanArgument pasteArgument = BooleanArgument.builder()
            .name("paste")
            .required(false)
            // The builder never populates options, so the accepted spellings are listed here.
            .options(List.of("true", "false", "on", "off", "enable", "disable"))
            .build();

    public GetWorldObjectsCommand(SimulatorWorldService worldService, ObjectMapper objectMapper) {
        super("get-world-objects");
        this.worldService = worldService;
        this.objectMapper = objectMapper;
        this.worldArgument = StringArgument.builder()
                .name("world")
                .required(false)
                .tabCompleter((_, input) -> worldIds(input))
                .build();

        setAliases(CommandUtils.getAllAliases("get-world-objects"));
        setPermission("simulator.get-world-objects");
        setArguments(nameArgument, tagArgument, worldArgument, pasteArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String name = orAny(execution.getArgumentValue(nameArgument));
        String tag = orAny(execution.getArgumentValue(tagArgument));
        String world = orAny(execution.getArgumentValue(worldArgument));
        boolean paste = Boolean.TRUE.equals(execution.getArgumentValue(pasteArgument));
        if (paste && !execution.getSender().hasPermission(PASTE_PERMISSION)) {
            execution.getSender().sendMessage("You do not have permission to publish a listing.");
            return;
        }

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

        Report report = report(name, tag, worlds);
        if (paste) {
            paste(execution.getSender(), report);
        } else {
            print(execution, report);
        }
    }

    // ---------------------------------------------------------------- reporting

    /**
     * A map object plus the kind of map it was loaded from, since points, spawns and items all
     * share the {@link WorldPoint} type and are otherwise indistinguishable.
     */
    private record Entry(String kind, WorldObject object) {
    }

    /**
     * A rendered listing: a header, one group per world that matched, and one line per object.
     * The caller decides how to deliver it and whether to truncate it.
     */
    private record Report(List<String> lines, int found) {

        String summary() {
            return found == 0 ? "No matching objects." : "Found %d object(s).".formatted(found);
        }
    }

    /**
     * Renders every object matching the filters, grouped by kind: points, spawns, items, zones,
     * paths, then schematics. Each group is ordered by position so the listing is stable. The
     * world id is repeated on every object line, so a shared listing stays readable after lines
     * are filtered, sorted or pasted into a different context.
     */
    private static Report report(String name, String tag, List<SimulatorWorld> worlds) {
        List<String> lines = new ArrayList<>();
        lines.add("Objects%s (%s), searching %d world(s):".formatted(
                name == null ? "" : " '" + name + "'",
                tag == null ? "any tag" : "tag " + tag,
                worlds.size()));

        int found = 0;
        for (SimulatorWorld simulatorWorld : worlds) {
            List<Entry> entries = findObjects(simulatorWorld.getMap(), name, tag);
            if (entries.isEmpty()) {
                continue;
            }
            found += entries.size();
            String world = simulatorWorld.getId();
            lines.add("[%s] %s".formatted(world, simulatorWorld.getDisplayName()));
            entries.forEach(entry -> lines.add("  " + describe(entry, world)));
        }
        return new Report(List.copyOf(lines), found);
    }

    /**
     * A supplied name is a key of every one of these maps, so it is looked up directly. An absent
     * name has to scan, because the keyed lookups return nothing for an absent key and
     * {@code hasName(null)} is a wildcard.
     */
    private static List<Entry> findObjects(BaseWorld map, String name, String tag) {
        List<Entry> entries = new ArrayList<>();
        boolean all = name == null;

        addPoints(entries, "point", all ? flatten(map.getPoints()) : map.getPoints(name), name, tag);
        addPoints(entries, "spawn", all ? flatten(map.getSpawns()) : map.getSpawns(name), name, tag);
        addPoints(entries, "item", all ? flatten(map.getItems()) : map.getItems(name), name, tag);

        List<WorldZone> zones = all
                ? List.copyOf(map.getZones().values())
                : map.getZone(name).map(List::of).orElseGet(List::of);
        zones.stream()
                .filter(zone -> zone.hasName(name) && zone.hasTag(tag))
                .sorted(Comparator.comparing(WorldZone::getMinVector))
                .forEach(zone -> entries.add(new Entry("zone", zone)));

        // A path never carries a tag, so hasTag only lets it through when no tag was requested.
        (all ? map.getPaths().values().stream() : map.getPath(name).stream())
                .filter(path -> path.hasName(name) && path.hasTag(tag))
                .sorted(Comparator.comparing(WorldPath::getName))
                .forEach(path -> entries.add(new Entry("path", path)));

        (all ? map.getSchematics().values().stream() : map.getSchematic(name).stream())
                .filter(schematic -> schematic.hasName(name) && schematic.hasTag(tag))
                .sorted(Comparator.comparing(WorldSchematic::getMinVector))
                .forEach(schematic -> entries.add(new Entry("schematic", schematic)));

        return entries;
    }

    private static List<WorldPoint> flatten(Map<String, List<WorldPoint>> source) {
        return source.values().stream().flatMap(List::stream).toList();
    }

    private static void addPoints(List<Entry> entries, String kind, List<WorldPoint> points,
                                  String name, String tag) {
        points.stream()
                .filter(point -> point.hasName(name) && point.hasTag(tag))
                .sorted(Comparator.comparing(WorldPoint::getPositionVector))
                .forEach(point -> entries.add(new Entry(kind, point)));
    }

    private static String describe(Entry entry, String worldId) {
        WorldObject object = entry.object();
        if (object instanceof WorldPoint point) {
            return "%s %s world=%s at %s tag=%s".formatted(
                    entry.kind(), point.getName(), worldId, format(point.getLocation()), tag(point.getTag()));
        }
        // A schematic is a zone too, so it has to be matched before the generic zone branch.
        if (object instanceof WorldSchematic schematic) {
            return "schematic %s world=%s min=%s max=%s center=%s size=%s paste=%s tag=%s".formatted(
                    schematic.getName(), worldId,
                    format(schematic.getMin()), format(schematic.getMax()),
                    format(schematic.getCenter()), format(schematic.getSize()),
                    format(schematic.getPasteCenter()), tag(schematic.getTag()));
        }
        if (object instanceof WorldZone zone) {
            return "zone %s world=%s min=%s max=%s center=%s size=%s volume=%s tag=%s".formatted(
                    zone.getName(), worldId,
                    format(zone.getMin()), format(zone.getMax()), format(zone.getCenter()),
                    format(zone.getSize()), format(zone.getVolume()), tag(zone.getTag()));
        }
        if (object instanceof WorldPath path) {
            // Color.toString() returns a section sign code, which has no business in a text listing.
            return "path %s world=%s start=%s end=%s vertices=%d length=%s color=%s".formatted(
                    path.getName(), worldId,
                    path.getStart().map(GetWorldObjectsCommand::format).orElse("-"),
                    path.getEnd().map(GetWorldObjectsCommand::format).orElse("-"),
                    path.getVertexVectors().size(), format(path.getLength()),
                    path.getColor() == null ? "-" : path.getColor().name());
        }
        return "%s %s world=%s (cannot be rendered as %s)".formatted(
                entry.kind(), object.getName(), worldId, object.getClass().getName());
    }

    private static String format(Location location) {
        return String.format(Locale.ROOT, "%.1f, %.1f, %.1f", location.getX(), location.getY(), location.getZ());
    }

    private static String format(V3 vector) {
        return String.format(Locale.ROOT, "%.1f, %.1f, %.1f", vector.getX(), vector.getY(), vector.getZ());
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String tag(String tag) {
        return tag == null || tag.isBlank() ? "-" : tag;
    }

    /**
     * Joins the report into a single document, cutting on a line boundary and never splitting a
     * surrogate pair, and records how much was dropped so a truncated listing is not mistaken for
     * a complete one.
     */
    private static String content(Report report) {
        String joined = String.join("\n", report.lines()) + "\n" + report.summary() + "\n";
        if (joined.length() <= MAX_CONTENT_CHARS) {
            return joined;
        }
        // A cut just before a newline never splits a surrogate pair, because the character at the
        // newline's own index is the newline, so only the hard cut has to be checked.
        int cut = joined.lastIndexOf('\n', MAX_CONTENT_CHARS);
        if (cut <= 0) {
            cut = MAX_CONTENT_CHARS;
            if (cut > 0 && Character.isHighSurrogate(joined.charAt(cut - 1))) {
                cut--;
            }
        }
        return joined.substring(0, cut)
                + "\n... truncated at %d of %d characters, %d object(s) found.\n"
                .formatted(cut, joined.length(), report.found());
    }

    // ------------------------------------------------------------------ delivery

    private void print(BukkitCommandExecution execution, Report report) {
        BukkitCommandSender sender = execution.getSender();
        List<String> lines = report.lines();
        int shown = Math.min(lines.size(), MAX_LINES);
        lines.subList(0, shown).forEach(sender::sendMessage);
        if (lines.size() > shown) {
            sender.sendMessage("... and %d more line(s), narrow the query with a world or a tag."
                    .formatted(lines.size() - shown));
        }
        sender.sendMessage(report.summary());
    }

    private static BaseComponent[] link(String message, String url) {
        BaseComponent component = new TextComponent(TextComponent.fromLegacyText("§a" + message + ": §f" + url));
        component.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{
                new TextComponent("§fClick to open, expires in " + EXPIRE_SECONDS / 3600 + "h")
        }));
        return new BaseComponent[]{component};
    }

    private void paste(BukkitCommandSender sender, Report report) {
        String content = content(report);
        int found = report.found();
        sender.sendMessage("Uploading %d object(s), %d characters...".formatted(found, content.length()));

        Thread.startVirtualThread(() -> {
            try {
                String url = upload(content);
                String message = "Pasted %d object(s), %d characters".formatted(found, content.length());
                scheduleHandler(() -> sender.sendMessage(link(message, url)));
            } catch (Exception e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                // The upstream response can be an error payload, so it goes to the log, not to chat.
                log.error("Failed to upload world object listing. chars={}, objects={}", content.length(), found, e);
                scheduleHandler(() -> sender.sendMessage("Failed to upload the listing, see the server log for details."));
            }
        });
    }

    private String upload(String content) throws IOException, InterruptedException {
        String boundary = "----SimulatorWorldPointsBoundary" + System.nanoTime();
        HttpRequest request = HttpRequest.newBuilder(UPLOAD_URI)
                .timeout(TIMEOUT)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody(boundary, content)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() / 100 != 2) {
            throw new IOException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return extractUrl(response.body());
    }

    private static byte[] multipartBody(String boundary, String content) {
        String head = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"expire\"\r\n\r\n"
                + EXPIRE_SECONDS + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + FILE_NAME + "\"\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\n\r\n";
        String tail = "\r\n--" + boundary + "--\r\n";

        byte[] headBytes = head.getBytes(StandardCharsets.UTF_8);
        byte[] bodyBytes = content.getBytes(StandardCharsets.UTF_8);
        byte[] tailBytes = tail.getBytes(StandardCharsets.UTF_8);
        byte[] body = new byte[headBytes.length + bodyBytes.length + tailBytes.length];
        System.arraycopy(headBytes, 0, body, 0, headBytes.length);
        System.arraycopy(bodyBytes, 0, body, headBytes.length, bodyBytes.length);
        System.arraycopy(tailBytes, 0, body, headBytes.length + bodyBytes.length, tailBytes.length);
        return body;
    }

    private String extractUrl(String responseBody) throws IOException {
        Map<String, Object> response = objectMapper.readValue(responseBody, RESPONSE_TYPE);
        if (response.get("data") instanceof Map<?, ?> data && data.get("url") instanceof String url && !url.isBlank()) {
            return url;
        }
        if (response.get("urls") instanceof List<?> urls && !urls.isEmpty() && urls.getFirst() instanceof String url) {
            return url;
        }
        throw new IOException("Upload response did not contain a url: " + responseBody);
    }

    // ---------------------------------------------------------- filters and worlds

    /**
     * World ids starting with {@code prefix}, in report order. The commander filters completions
     * by prefix as well; keeping the filter here makes this completer self-contained.
     */
    private List<String> worldIds(String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return worldService.getWorlds().stream()
                .sorted(WORLD_ORDER)
                .map(SimulatorWorld::getId)
                .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(lower))
                .toList();
    }

    /**
     * Tab completion is case-insensitive, so an exactly matching id is preferred but not required.
     */
    private Optional<SimulatorWorld> resolveWorld(String id) {
        Optional<SimulatorWorld> exact = worldService.getWorld(id);
        return exact.isPresent() ? exact : worldService.getWorlds().stream()
                .filter(candidate -> candidate.getId().equalsIgnoreCase(id))
                .min(WORLD_ORDER);
    }

    /**
     * Turns a literal {@code "null"} argument into an absent one, so that a caller which cannot
     * omit an optional argument can still pass "no filter".
     */
    private static String orAny(String value) {
        return NULL_LITERAL.equals(value) ? null : value;
    }

}
