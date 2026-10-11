package dev.matswuuu.simulator.world.command;

import com.github.luben.zstd.ZstdOutputStream;
import dev.matswuuu.simulator.util.CommandUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;
import org.bukkit.World;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.sender.BukkitCommandSender;
import ru.cristalix.core.commander.type.CommandExecutorType;
import ru.cristalix.core.map.BukkitWorldLoader;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapListDataItem;
import ru.cristalix.core.map.MapVersion;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * Packages a map's world folder as a zstd compressed tar, uploads it to tmpfiles.org and replies
 * with a download link, so that handing somebody a map does not mean a transfer or a world save over
 * chat.
 * <p>
 * The work is a {@link CompletableFuture} chain because almost none of it may run on the main thread.
 * The first stage is the map service's version lookup, and only {@code world.save()} and
 * {@code world.getWorldFolder()} are main thread stages: the save because {@code UtilWorld.createWorld}
 * turns auto save off, so nothing else flushes the region files or {@code level.dat} and the archive
 * would carry whatever an unrelated save left behind, and the folder lookup because Bukkit answers it
 * there. Loading goes to the map service's IO executor with the world creation posted back to the main
 * thread; compression, the folder deletion and the HTTP round trip run on the injected virtual thread
 * executor.
 * <p>
 * A map {@link SimulatorWorldService} has already loaded is archived where it stands and left
 * loaded, because it may have players in it and unloading it would break the running server. Only a
 * world this command loaded itself is unloaded and deleted afterwards. The staged archive is deleted
 * on upload, and left on disk when it is too big to publish.
 * <p>
 * Archiving a live world is not an atomic snapshot of it. The world keeps ticking while its folder is
 * read, and a region file that is rewritten part way through the walk can be archived half written.
 * That is accepted rather than refused, because the alternative is not handing out a map that is
 * running at all. If a guaranteed snapshot is ever needed, the world has to be quiesced first: save it,
 * then either unload it or hold its chunks still for the length of the walk.
 * <p>
 * tmpfiles.org caps a file at {@value #MAX_UPLOAD_BYTES} bytes and retention at two days, so an
 * over cap archive is not uploaded at all and its path is reported instead. The link that comes back
 * is a direct download link, and it is not a permanent record.
 */
@Slf4j
public class UploadMapCommand extends BukkitCommand {

    /** tmpfiles.org's documented per file cap; an archive over this is staged, never uploaded. */
    private static final long MAX_UPLOAD_BYTES = 100L * 1024 * 1024;

    private static final URI UPLOAD_URI = URI.create("https://tmpfiles.org/api/v1/upload");
    /** tmpfiles.org retention in seconds; 172800 is its maximum, its default is one hour. */
    private static final int EXPIRE_SECONDS = 172_800;
    /** An order of magnitude over the text upload beside it: this one carries a whole world. */
    private static final Duration TIMEOUT = Duration.ofMinutes(10);
    /**
     * A bound on the whole pipeline rather than on the upload inside it, and deliberately larger
     * than {@link #TIMEOUT}: the download, unzip, world creation and compression stages around the
     * HTTP request are not individually bounded at all. It exists for one case, which is the server
     * stopping mid upload: {@code postToMainThread} only enqueues, so if the main thread never runs
     * the stage again the pipeline never completes and an unbounded wait would park its thread, and
     * its finally block with it, for the life of the process.
     */
    private static final Duration PIPELINE_TIMEOUT = Duration.ofMinutes(30);
    private static final TypeReference<Map<String, Object>> RESPONSE_TYPE = new TypeReference<>() {
    };

    /**
     * Archives are staged under the server's working directory, absolute so the path reported to a
     * caller whose map was too big is one they can act on. Deliberately not the map service's tmp
     * directory: {@code cleanTmp()} wipes that, and it would take every loaded map world with it.
     */
    private static final Path UPLOAD_DIRECTORY = Path.of("map-uploads").toAbsolutePath();
    private static final String ARCHIVE_EXTENSION = ".tar.zst";

    /**
     * The upload response is parsed by a mapper of this command's own. It takes just the map
     * service, the world service and an executor, so it cannot borrow the shared instance the rest
     * of the plugin is handed, and the document it reads is a foreign API response that none of the
     * plugin's custom serializers apply to in any case.
     */
    private static final ObjectMapper RESPONSE_MAPPER = JsonMapper.builder().build();

    private final IMapService mapService;
    private final SimulatorWorldService worldService;
    private final Executor executor;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    /**
     * The main thread as a task executor, resolved once on the thread this command is registered on.
     * Every posting from the pipeline goes through this rather than through a fresh
     * {@code MinecraftServer.SERVER::postToMainThread}, so the server reference is read on the main
     * thread that set it and not from a compression or upload thread.
     */
    private final Executor mainThread = MinecraftServer.SERVER::postToMainThread;
    /**
     * Two runs of one map would write the same staged archive and, worse, would each load a second
     * copy of a world the other is still holding, so one at a time per archive base name. The key is
     * that name rather than the raw {@code category:map}, because that is the file the exclusion is
     * for: two spellings of one name sanitize onto one archive, and only a guard keyed on the same
     * value proves that it covers the artifact.
     */
    private final Set<String> inFlight = ConcurrentHashMap.newKeySet();

    /**
     * No completer on either argument, deliberately. The map service has no API that lists
     * categories: {@code getAllData()} is the only candidate and it throws
     * {@link UnsupportedOperationException}, and a completer that threw would take tab completion
     * down for the whole command. Completing {@code map} needs more than that list, though: it needs
     * a network call to the map server, {@code getLatestMapsByType} is the same unbounded blocking
     * HTTP the first pipeline stage has to be kept off the main thread for, and Bukkit dispatches tab
     * completion on the main thread. The commander cannot help either, because the Bukkit adapter
     * only ever reaches the synchronous {@code TabCompleter}: its {@code tabComplete} calls
     * {@code Command.tabComplete}, which goes to {@code completeArgument} and on to the synchronous
     * {@code CommandArgument.tabComplete}. The {@code asyncTabComplete} route
     * ({@code asyncCompleteArgument} and {@code CommandArgument.asyncTabComplete}) is never reached
     * from it, so declaring one would silently do nothing while appearing to work. An unbounded HTTP
     * call on the main thread on every Tab press is worse than no completion at all.
     */
    private final StringArgument categoryArgument = StringArgument.builder()
            .name("category")
            .required(true)
            .build();
    private final StringArgument mapArgument = StringArgument.builder()
            .name("map")
            .required(true)
            .build();

    public UploadMapCommand(IMapService mapService,
                            SimulatorWorldService worldService,
                            Executor executor) {
        super("uploadmap");
        this.mapService = mapService;
        this.worldService = worldService;
        this.executor = executor;

        setAliases(CommandUtils.getAllAliases("uploadmap"));
        setPermission("simulator.upload-map");
        // Nothing here dereferences a player, and console is a natural caller of an admin command.
        setAllowedExecutors(CommandExecutorType.CONSOLE, CommandExecutorType.PLAYER);
        setArguments(categoryArgument, mapArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        BukkitCommandSender sender = execution.getSender();
        String category = execution.getArgumentValue(categoryArgument);
        String map = execution.getArgumentValue(mapArgument);
        String key = category + ":" + map;
        // Derived once, here, and used for both the guard and the filename, so the two cannot drift.
        // "x y-z" and "x-y z" are one map as far as the archive is concerned and one as far as the
        // guard has to be concerned, or the two would truncate and delete the same file at once.
        String base = sanitize(category) + "-" + sanitize(map);
        if (!inFlight.add(base)) {
            sender.sendMessage("An upload for " + key + " is already in progress.");
            return;
        }

        AtomicReference<Loaded> owned = new AtomicReference<>();
        boolean handedOff = false;
        try {
            Optional<SimulatorWorld> live = findLoaded(category, map);
            CompletableFuture<Loaded> source;
            if (live.isPresent()) {
                // Already running, and therefore possibly full of players: its folder is archived as
                // it stands and the world is left exactly as it was found.
                sender.sendMessage("Loading " + key + "...");
                sender.sendMessage("§7" + key + " is already loaded, archiving it in place.");
                source = CompletableFuture.completedFuture(new Loaded(live.get().getMap().getWorld(), false));
            } else {
                source = load(sender, key, category, map, owned);
            }
            archive(sender, key, base, category, map, source, owned);
            // From here the key belongs to archive(), which releases it and the world itself once on
            // every path including the timeout. Anything that throws before this line has left the key
            // behind, because Command.invokeHandler only swallows the throw and reports a generic
            // error, so the release happens here instead of there.
            handedOff = true;
        } finally {
            if (!handedOff) {
                inFlight.remove(base);
            }
        }
    }

    /**
     * Resolves the map's latest version and loads it, without touching the main thread.
     * <p>
     * The lookup is the first stage of the pipeline rather than a call in {@link #onHandle} because
     * {@code IMapService} answers it through a plain {@code URLConnection} that sets neither a
     * connect nor a read timeout. A slow, unreachable or DNS blackholed map server would otherwise
     * hold the main thread for the operating system's TCP timeout on every use of this command, and
     * the timeouts cannot be added here: the map service builds the connection itself.
     */
    private CompletableFuture<Loaded> load(BukkitCommandSender sender, String key,
                                           String category, String map, AtomicReference<Loaded> owned) {
        return CompletableFuture
                .supplyAsync(() -> mapService.getLatestMapByGameTypeAndMapName(category, map), executor)
                .thenApply(found -> found.map(MapListDataItem::getLatest))
                // The composition lambda runs on the thread that completed the stage before it, which
                // is an executor thread, so loadMap below is still made off the main thread.
                .thenCompose(version -> {
                    if (version.isEmpty()) {
                        // The answer to the question that was asked, not a fault: the sender is told
                        // here and nowhere else, and no "Loading ..." has been printed for a map that
                        // is never loaded, so there is no progress line to contradict it.
                        scheduleHandler(() -> sender.sendMessage("Unknown map: " + key));
                        return CompletableFuture.failedFuture(new UnknownMapException(key));
                    }
                    // Posted rather than sent, so it goes out on the main thread like every other
                    // message, and printed only now that the map is known to exist.
                    scheduleHandler(() -> sender.sendMessage("Loading " + key + "..."));
                    return loadWorld(version.get(), owned);
                });
    }

    private CompletableFuture<Loaded> loadWorld(MapVersion version, AtomicReference<Loaded> owned) {
        return mapService
                // The two argument overload hands Runnable::run to both executors, so the whole
                // download, unzip and world create would run inline on the main thread this
                // method was reached from and freeze the server for the length of it. With the IO
                // executor on virtual threads the fetch and unzip stay off the main thread, and
                // the load executor is what puts world creation back on it, where Bukkit needs it.
                .<World>loadMap(version, BukkitWorldLoader.INSTANCE, executor, mainThread)
                // Ownership is claimed here, on the raw load future, and not in a stage after the
                // conversion: the map service has already created and registered the world with
                // Bukkit by the time this completes, and BaseWorld.from runs a conversion full of
                // requireNonNull that a malformed BuildWorldState throws out of. Claiming it only
                // after that left the world loaded and ticking for the rest of the process, with
                // release() holding nothing to release.
                .whenComplete((loadedMap, error) -> {
                    if (loadedMap != null) {
                        owned.set(new Loaded(loadedMap.getWorld(), true));
                    }
                })
                .thenApply(BaseWorld::from)
                .thenApply(baseWorld -> new Loaded(baseWorld.getWorld(), true));
    }

    /**
     * Drives the pipeline off the main thread and owns everything that has to happen once, whatever
     * the outcome: the concurrency key is released and a world this command loaded is unloaded and
     * deleted. The only caller that hands it work, and the only place those are released.
     */
    private void archive(BukkitCommandSender sender, String key, String base,
                         String category, String map,
                         CompletableFuture<Loaded> source, AtomicReference<Loaded> owned) {
        CompletableFuture<Archive> staged = source
                .thenApplyAsync(loaded -> prepare(loaded.world()), mainThread)
                .thenApplyAsync(folder -> compress(folder, base), executor);

        Thread.startVirtualThread(() -> {
            try {
                // Bounded, and it fails through the normal path so the finally block below still
                // runs: an unbounded wait on a stopped server leaks the key and the world with it.
                staged.thenAcceptAsync(archive -> publish(archive, key, category, map, sender), executor)
                        .get(PIPELINE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail(sender, key, category, map, e);
            } catch (ExecutionException | TimeoutException e) {
                fail(sender, key, category, map, e);
            } finally {
                inFlight.remove(base);
                release(owned.get());
            }
        });
    }

    // ------------------------------------------------------------------- pipeline

    /**
     * A world to archive, plus whether this command is the one holding it, which is the only thing
     * that decides whether it may be unloaded and deleted afterwards.
     */
    private record Loaded(World world, boolean loadedHere) {
    }

    /** A staged archive, and how big it turned out to be. */
    private record Archive(Path path, String name, long size) {
    }

    /**
     * Carries an unknown map through the pipeline instead of out of the command body.
     * <p>
     * {@link #archive} is the single owner of the concurrency key and of a world this command
     * loaded, and it can only promise to release both if it is reached. So an unknown map completes
     * the pipeline with a failure rather than returning early from {@link #onHandle}, and {@link #fail}
     * recognises it and adds nothing to what the version stage already told the sender.
     */
    private static final class UnknownMapException extends RuntimeException {

        private UnknownMapException(String key) {
            super("Unknown map: " + key);
        }
    }

    /**
     * Flushes the world and answers the folder to archive.
     * <p>
     * {@code save()} is not optional: map worlds are created with auto save off, so it is the only
     * thing that writes the region files and {@code level.dat} out, and skipping it would archive a
     * stale world. {@code getWorldFolder()} is used rather than a path built from the world name
     * because {@code BukkitWorldLoader} names a map world with an absolute unpack path, so anything
     * computed from the name would point at the wrong directory; the folder is the authoritative data
     * directory, and is null only in principle, hence the check rather than an NPE later on.
     */
    private Path prepare(World world) {
        world.save();
        File folder = world.getWorldFolder();
        if (folder == null) {
            throw new IllegalStateException("World has no data folder to archive: " + world.getName());
        }
        return folder.toPath();
    }

    /**
     * Writes the staged archive for {@code base}. The base name is passed in rather than rebuilt
     * here so that the file this writes and the key {@link #inFlight} holds are the same value.
     */
    private Archive compress(Path worldFolder, String base) {
        Path archive = UPLOAD_DIRECTORY.resolve(base + ARCHIVE_EXTENSION);
        try {
            Files.createDirectories(UPLOAD_DIRECTORY);
            try (OutputStream fileOut = Files.newOutputStream(archive);
                 ZstdOutputStream zstdOut = new ZstdOutputStream(fileOut)) {
                writeArchive(zstdOut, worldFolder, base);
            }
            long size = Files.size(archive);
            log.debug("Staged a map archive. archive={}, bytes={}", archive, size);
            return new Archive(archive, base + ARCHIVE_EXTENSION, size);
        } catch (IOException e) {
            // Whatever is on disk after a failed write is not a shorter archive, it is a structurally
            // invalid one: the try with resources above still closed the tar writer, so its two zero
            // block trailer has been written at an offset that is not a block boundary. Deleting it
            // keeps a later over cap report from pointing an operator at something that cannot be
            // extracted, and the delete is in its own try so it cannot mask this failure.
            deleteQuietly(archive, "a partial map archive");
            // A pipeline stage is a Function or a Consumer, neither of which can throw, so the checked
            // failure is bridged here and taken back apart in unwrap().
            throw new UncheckedIOException(e);
        }
    }

    private void publish(Archive archive, String key, String category, String map, BukkitCommandSender sender) {
        try {
            if (archive.size() > MAX_UPLOAD_BYTES) {
                // Deliberately neither an error nor a deletion: the archive is a complete, working
                // world save that only needs moving by hand, and the size is reported so the caller
                // knows that.
                log.warn("Map archive is over the upload cap and was not uploaded. map={}, category={}, bytes={}, capBytes={}, archive={}",
                        map, category, archive.size(), MAX_UPLOAD_BYTES, archive.path());
                scheduleHandler(() -> sender.sendMessage("§c" + key + " is " + archive.size()
                        + " bytes, over the " + MAX_UPLOAD_BYTES + " byte upload cap."));
                scheduleHandler(() -> sender.sendMessage("§fThe archive was left at §a" + archive.path()));
                return;
            }
            try {
                String url = upload(archive.path(), archive.name());
                scheduleHandler(() -> sender.sendMessage(
                        link("Uploaded " + key + ", " + archive.size() + " bytes", url)));
            } finally {
                // Staging is scratch space, so a failed upload clears it too. The over cap branch
                // above returns before this try, which is what keeps that copy.
                deleteQuietly(archive.path(), "a staged map archive");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            // The HTTP client reports cancellation this way, so the interrupt is left set and the
            // pipeline still gets a failure to report.
            Thread.currentThread().interrupt();
            throw new CompletionException(e);
        }
    }

    /**
     * Unloads and deletes a world this command loaded. Best effort throughout: a cleanup failure must
     * not turn a successful upload into a reported failure. {@code Bukkit.unloadWorld} is called
     * directly rather than through {@code WorldUtils.unloadWorld}, which throws a
     * {@link RuntimeException} for both of the two things this method has to survive, and which reads
     * {@code getWorldFolder()} a second time for a deletion of its own.
     */
    private void release(Loaded owned) {
        // Only a world this command loaded itself. One that was already live belongs to
        // SimulatorWorldService and may have players in it, so unloading it here would break the
        // running server rather than tidy up after this command.
        if (owned == null || !owned.loadedHere()) {
            return;
        }
        World world = owned.world();
        scheduleHandler(() -> {
            // Read here rather than before the hop, so the only Bukkit calls outside this lambda are
            // the two the class javadoc names as main thread stages.
            String name = world.getName();
            // save false: the folder is about to be deleted, so there is nothing a save would leave
            // behind, and the archive has already been written out of it.
            if (!Bukkit.unloadWorld(world, false)) {
                log.warn("Could not unload a world this command loaded, so its folder was left on disk. world={}", name);
                return;
            }
            File folder = world.getWorldFolder();
            if (folder == null) {
                log.warn("Unloaded a world this command loaded, but it reported no data folder to delete. world={}", name);
                return;
            }
            // Off the main thread, because it is not cheap: deleting 1110 entries of 68 MiB measures
            // at 129 ms and 5611 entries of 87 MiB at 386 ms, which is about nineteen ticks at twenty
            // ticks a second, and a long lived map world's region, playerdata, stats and data folders
            // scale linearly from there. This runs after every successful upload.
            Thread.startVirtualThread(() -> {
                try {
                    FileUtils.deleteDirectory(folder);
                } catch (IOException e) {
                    log.warn("Could not delete the folder of a world this command loaded. folder={}", folder, e);
                }
            });
        });
    }

    /**
     * Reports a failure to the sender without putting what actually went wrong into chat, and hands
     * the whole exception to the log, where the upstream response and the stack are readable.
     */
    private void fail(BukkitCommandSender sender, String key, String category, String map, Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof UnknownMapException) {
            // Already sent, in the stage that found it. A stack trace in the log and a second generic
            // line in chat would bury the one line that answers the question.
            return;
        }
        log.error("Failed to upload a map archive. map={}, category={}", map, category, cause);
        scheduleHandler(() -> sender.sendMessage(
                "Failed to upload " + key + ", see the server log for details."));
    }

    /** The pipeline wraps everything it throws, and only the cause is worth a log line. */
    private static Throwable unwrap(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException || cause instanceof ExecutionException
                || cause instanceof UncheckedIOException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    /** Best effort, and never able to mask the failure that prompted it. */
    private static void deleteQuietly(Path path, String what) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            // The next run of the same map overwrites the same path, so a stale file is an annoyance
            // and not a fault worth reporting over whatever really went wrong.
            log.warn("Could not delete %s. path={}", what, path, e);
        }
    }

    // ------------------------------------------------------------------- delivery

    private static BaseComponent[] link(String message, String url) {
        BaseComponent component = new TextComponent(TextComponent.fromLegacyText("§a" + message + ": §f" + url));
        component.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        component.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{
                new TextComponent("§fClick to open, expires in " + EXPIRE_SECONDS / 3600 + "h")
        }));
        return new BaseComponent[]{component};
    }

    private String upload(Path archive, String fileName) throws IOException, InterruptedException {
        String boundary = "----SimulatorMapArchiveBoundary" + System.nanoTime();
        HttpRequest request = HttpRequest.newBuilder(UPLOAD_URI)
                .timeout(TIMEOUT)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                // The file half is ofFile, so the archive is streamed off disk as the request is
                // written: ofByteArray would first pull up to the whole 100 MiB cap into one array.
                .POST(HttpRequest.BodyPublishers.concat(
                        HttpRequest.BodyPublishers.ofString(head(boundary, fileName), StandardCharsets.UTF_8),
                        HttpRequest.BodyPublishers.ofFile(archive),
                        HttpRequest.BodyPublishers.ofString(tail(boundary), StandardCharsets.UTF_8)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() / 100 != 2) {
            throw new IOException("HTTP " + response.statusCode() + ": " + response.body());
        }
        return directLink(extractUrl(response.body()));
    }

    private static String head(String boundary, String fileName) {
        return "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"expire\"\r\n\r\n"
                + EXPIRE_SECONDS + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
                + "Content-Type: application/zstd\r\n\r\n";
    }

    private static String tail(String boundary) {
        return "\r\n--" + boundary + "--\r\n";
    }

    private String extractUrl(String responseBody) throws IOException {
        Map<String, Object> response = RESPONSE_MAPPER.readValue(responseBody, RESPONSE_TYPE);
        if (response.get("data") instanceof Map<?, ?> data && data.get("url") instanceof String url && !url.isBlank()) {
            return url;
        }
        if (response.get("urls") instanceof List<?> urls && !urls.isEmpty() && urls.getFirst() instanceof String url) {
            return url;
        }
        throw new IOException("Upload response did not contain a url: " + responseBody);
    }

    /**
     * Turns the url tmpfiles.org answers with into the file itself. What it returns is an HTML
     * landing page, not the archive: its own download route is the same path with a {@code /dl}
     * segment after the host, and that is what is worth handing out.
     */
    private static String directLink(String url) {
        return url.replace("tmpfiles.org/", "tmpfiles.org/dl/");
    }

    // --------------------------------------------------------------- maps and files

    /**
     * The already loaded world for a category and map, if there is one. {@link SimulatorWorldService}
     * loads every configured world at startup out of this same map server, so the requested map is
     * often already running, and it has to be recognised rather than loaded a second time. A typed
     * spelling that does not match any configured id exactly is still accepted as the world it
     * names, case insensitively: a map that is already loaded has to be archived where it stands,
     * and refusing on a capital letter would load a second copy of a running world to get the same
     * bytes.
     */
    private Optional<SimulatorWorld> findLoaded(String category, String map) {
        List<SimulatorWorld> worlds = List.copyOf(worldService.getWorlds());
        Optional<SimulatorWorld> exact = worlds.stream()
                .filter(world -> matches(world.getMap().getGroup(), category)
                        && matches(world.getMap().getName(), map))
                .findFirst();
        return exact.isPresent() ? exact : worlds.stream()
                .filter(world -> matches(world.getMap().getGroup(), category, true)
                        && matches(world.getMap().getName(), map, true))
                .findFirst();
    }

    private static boolean matches(String left, String right) {
        return Objects.equals(left, right);
    }

    private static boolean matches(String left, String right, boolean ignoreCase) {
        return left == null ? right == null : (ignoreCase ? left.equalsIgnoreCase(right) : left.equals(right));
    }

    /**
     * A supplied category or map is user input and becomes part of a filename, so anything outside
     * {@code [A-Za-z0-9._-]} is replaced rather than escaped: no separator survives, and therefore no
     * argument can reach outside the staging directory or name a directory instead of a file.
     */
    private static String sanitize(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean safe = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '.' || c == '_' || c == '-';
            result.append(safe ? c : '_');
        }
        String sanitized = result.toString();
        // "." and ".." name directories rather than a file, so neither survives as an archive name.
        if (sanitized.isEmpty() || sanitized.chars().allMatch(c -> c == '.')) {
            return "_";
        }
        return sanitized;
    }

    /**
     * The ustar mtime in whole seconds, never negative. {@link Files#getLastModifiedTime} answers a
     * signed long, and a pre 1970 timestamp formats as more than the eleven octal digits its field
     * holds, which is a field that cannot be written at all rather than a date the extractor reads.
     */
    private static long lastModified(Path path) throws IOException {
        return Math.max(0L, Files.getLastModifiedTime(path).toMillis() / 1000);
    }

    // ----------------------------------------------------------------- tar writing

    /**
     * Writes a world folder as a tar into a sink the caller owns. The sink is a parameter rather than
     * something opened here so that the tar bytes can be read straight out of a test, and so that
     * {@link #compress} is the one place that knows about files and about compression: one pass and
     * one file on disk, with no uncompressed {@code .tar} stage, so a world that is hundreds of
     * megabytes expanded is never written twice. Hand written because event-plugin shades no
     * dependencies of its own, so a new library on :plugin would not be packaged there and would
     * fail at runtime.
     */
    static void writeArchive(OutputStream out, Path worldFolder, String rootName) throws IOException {
        try (TarWriter tar = new TarWriter(out)) {
            // ONE top level directory, so that extracting the archive cannot scatter a world's files
            // into whatever directory the extractor happened to be pointed at.
            tar.writeDirectory(rootName + "/", lastModified(worldFolder));
            List<Path> entries;
            try (Stream<Path> walk = Files.walk(worldFolder)) {
                // Sorted, so the same world archives to the same bytes twice and two uploads of one
                // map are comparable. That only holds because every pad in the output is a buffer of
                // real zeros: an earlier version padded out of a block sized buffer, which the
                // compressor read past the end of, so two archives of one unchanged folder differed.
                entries = walk.sorted().toList();
            }
            for (Path entry : entries) {
                if (entry.equals(worldFolder)) {
                    // Already written above, as the single top level directory.
                    continue;
                }
                String name = rootName + "/" + worldFolder.relativize(entry);
                if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                    tar.writeDirectory(name, lastModified(entry));
                } else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                    tar.writeFile(name, entry, Files.size(entry), lastModified(entry));
                } else {
                    // A socket or a fifo left behind by a crash has no ustar record type and opening
                    // it could block the archive for good, so it is left out rather than read.
                    log.debug("Skipped a world archive entry that is neither a regular file nor a directory. entry={}", entry);
                }
            }
        }
    }

    /**
     * A POSIX ustar writer over whatever output it is given.
     * <p>
     * The header layout is the one every tar implementation reads: name, mode, uid, gid, size, mtime,
     * checksum, typeflag, linkname, magic, version, uname, gname, devmajor, devminor and a prefix for
     * a long name, in 512 byte blocks with every numeric field octal and NUL terminated.
     */
    private static final class TarWriter implements Closeable {

        private static final int BLOCK_SIZE = 512;
        /** GNU tar's default blocking factor; the output is padded to a multiple of it. */
        private static final int RECORD_SIZE = 10240;
        private static final int NAME_FIELD = 100;
        private static final int PREFIX_FIELD = 155;
        private static final int COPY_BUFFER_SIZE = 16 * 1024;
        private static final char TYPE_FILE = '0';
        private static final char TYPE_DIRECTORY = '5';
        // A leading zero is Java's octal literal prefix, so these are 0644 and 0755.
        private static final int FILE_MODE = 0644;
        private static final int DIRECTORY_MODE = 0755;
        private static final String MAGIC = "ustar\0";
        private static final String VERSION = "00";
        private static final String OWNER = "root";
        /** uid, gid, devmajor and devminor for an entry that has none of them. */
        private static final String UNSET_ID = "0000000\0";
        /** The file data padding and the two block trailer, which really are one block each. */
        private static final byte[] ZERO_BLOCK = new byte[BLOCK_SIZE];
        /**
         * The record padding, and deliberately a different buffer rather than a longer read out of
         * {@link #ZERO_BLOCK}.
         * <p>
         * A record is twenty blocks, so padding to one asks for up to twenty blocks worth of zeros
         * from a buffer that is only one block long, and nothing catches that. The sink here is a
         * {@code ZstdOutputStream}, and zstd-jni's {@code write(byte[], int, int)} overrides the one in
         * {@link OutputStream} with no bounds check at all: it computes {@code off + len} and hands
         * that to a native {@code compressStream}, with no {@code arraylength} instruction anywhere in
         * the method. So the read succeeds silently and writes up to 9 KiB of whatever followed the
         * buffer in the JVM heap, class metadata included, into an archive that is then compressed and
         * uploaded to a public url. Two buffers, so the intent holds whatever the sink happens to do
         * with the length it is given.
         */
        private static final byte[] ZERO_RECORD = new byte[RECORD_SIZE];

        private final OutputStream out;
        private long written;
        private boolean finished;

        private TarWriter(OutputStream out) {
            this.out = out;
        }

        private void writeDirectory(String name, long mtime) throws IOException {
            // A directory's size is zero and its name ends in a separator; that is what tells an
            // extractor the entry is a directory.
            writeHeader(name.endsWith("/") ? name : name + "/", TYPE_DIRECTORY, DIRECTORY_MODE, 0, mtime);
        }

        private void writeFile(String name, Path path, long size, long mtime) throws IOException {
            writeHeader(name, TYPE_FILE, FILE_MODE, size, mtime);
            long copied = 0;
            byte[] buffer = new byte[COPY_BUFFER_SIZE];
            try (InputStream in = Files.newInputStream(path)) {
                while (copied < size) {
                    int read = in.read(buffer, 0, (int) Math.min(buffer.length, size - copied));
                    if (read < 0) {
                        // The size came from a stat taken before the read, so a file truncated in
                        // between would otherwise pad itself with stale buffer bytes.
                        throw new IOException("File shrank while it was being archived: " + path);
                    }
                    write(buffer, 0, read);
                    copied += read;
                }
            }
            pad(size);
        }

        private void writeHeader(String name, char type, int mode, long size, long mtime) throws IOException {
            write(header(name, type, mode, size, mtime), 0, BLOCK_SIZE);
        }

        /**
         * One 512 byte header block. The checksum field is filled with spaces first, the block is
         * summed in that state, and only then is the real value written over it: a sum taken over a
         * finished header would count the checksum itself.
         */
        private static byte[] header(String name, char type, int mode, long size, long mtime) throws IOException {
            byte[] header = new byte[BLOCK_SIZE];
            byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
            int split = splitName(nameBytes);
            // A reader reassembles prefix + "/" + name, so the separator belongs to neither half.
            put(header, 0, NAME_FIELD, "name", name, split < 0 ? nameBytes
                    : Arrays.copyOfRange(nameBytes, split + 1, nameBytes.length));
            // Every field carries its own terminator, so that put's bounds check is also the check
            // that the value and its NUL still fit. A size of exactly 8 GiB is twelve octal digits,
            // which is a whole field with nothing left for the terminator, and a header whose size
            // field has no terminator is not a header any extractor can read.
            put(header, 100, 8, "mode", name, String.format(Locale.ROOT, "%07o", mode) + '\0');
            put(header, 108, 8, "uid", name, UNSET_ID);
            put(header, 116, 8, "gid", name, UNSET_ID);
            put(header, 124, 12, "size", name, String.format(Locale.ROOT, "%011o", size) + '\0');
            put(header, 136, 12, "mtime", name, String.format(Locale.ROOT, "%011o", mtime) + '\0');
            Arrays.fill(header, 148, 156, (byte) ' ');
            header[156] = (byte) type;
            // 157-256 is linkname, and NUL for anything that is not a link.
            put(header, 257, 6, "magic", name, MAGIC);
            put(header, 263, 2, "version", name, VERSION);
            put(header, 265, 32, "uname", name, OWNER);
            put(header, 297, 32, "gname", name, OWNER);
            put(header, 329, 8, "devmajor", name, UNSET_ID);
            put(header, 337, 8, "devminor", name, UNSET_ID);
            if (split >= 0) {
                put(header, 345, PREFIX_FIELD, "prefix", name, Arrays.copyOfRange(nameBytes, 0, split));
            }
            // Six octal digits, then NUL and space: the trailing space is what ustar readers expect.
            // Six is always enough, because a UTF-8 name byte tops out at 0xF4 and 512 of those sum to
            // less than 8^6.
            put(header, 148, 8, "checksum", name, String.format(Locale.ROOT, "%06o", checksum(header)) + "\0 ");
            return header;
        }

        /**
         * The index of the {@code '/'} a long name is cut at, or -1 when it fits the name field on
         * its own. ustar gives a name two fields, 100 and 155 bytes, and only a path that can be cut
         * between them is usable. The format also allows dropping characters, which is not an option
         * here: an archive that extracts to a different path than the one that was archived is
         * silently corrupt, so a name that cannot be cut is refused instead.
         */
        private static int splitName(byte[] name) throws IOException {
            if (name.length <= NAME_FIELD) {
                return -1;
            }
            // The name field has to hold everything after the cut and the prefix everything before it,
            // so the earliest usable slash is the one NAME_FIELD + 1 bytes from the end, and the
            // latest is the end of the prefix field.
            for (int index = Math.max(1, name.length - NAME_FIELD - 1);
                 index <= Math.min(PREFIX_FIELD, name.length - 2);
                 index++) {
                // A '/' is ASCII, so scanning bytes cannot land inside a multi byte character.
                if (name[index] == '/') {
                    return index;
                }
            }
            throw new IOException("Entry name does not fit in a ustar header: "
                    + new String(name, StandardCharsets.UTF_8));
        }

        /**
         * Writes a value into a fixed width ustar field. Anything past it stays NUL, which is the
         * terminator the field needs, so no field is ever padded with something else.
         * <p>
         * A value that does not fit is an entry that cannot be represented in a ustar header at all,
         * and it is raised as an {@link IOException} naming the entry and the field: this is reached
         * from {@code writeArchive}, whose callers handle that, and an operator gets the reason
         * rather than an unchecked exception with no entry in it. It stays the last line of defence
         * even so, for any field whose length is computed rather than checked beforehand.
         */
        private static void put(byte[] header, int offset, int fieldSize,
                                String field, String entry, String value) throws IOException {
            put(header, offset, fieldSize, field, entry, value.getBytes(StandardCharsets.US_ASCII));
        }

        private static void put(byte[] header, int offset, int fieldSize,
                                String field, String entry, byte[] value) throws IOException {
            if (value.length > fieldSize) {
                throw new IOException("Entry %s has a %s of %d bytes, which does not fit its %d byte ustar field"
                        .formatted(entry, field, value.length, fieldSize));
            }
            System.arraycopy(value, 0, header, offset, value.length);
        }

        /** Unsigned: a byte above 0x7F would come out negative and every checksum would be wrong. */
        private static int checksum(byte[] header) {
            int sum = 0;
            for (byte b : header) {
                sum += b & 0xFF;
            }
            return sum;
        }

        private void pad(long bytes) throws IOException {
            int remainder = (int) (bytes % BLOCK_SIZE);
            if (remainder != 0) {
                // At most a block and a byte, so one block of zeros is always enough here.
                write(ZERO_BLOCK, 0, BLOCK_SIZE - remainder);
            }
        }

        private void write(byte[] bytes, int offset, int length) throws IOException {
            out.write(bytes, offset, length);
            written += length;
        }

        /**
         * Two zero blocks end the archive, and the output is then padded to a multiple of
         * {@link #RECORD_SIZE}, which is what GNU tar warns about a short archive without. The pad
         * comes out of {@link #ZERO_RECORD} and not out of {@link #ZERO_BLOCK}: see there for what a
         * longer read out of a block sized buffer costs.
         */
        private void finish() throws IOException {
            if (finished) {
                return;
            }
            finished = true;
            write(ZERO_BLOCK, 0, BLOCK_SIZE);
            write(ZERO_BLOCK, 0, BLOCK_SIZE);
            int remainder = (int) (written % RECORD_SIZE);
            if (remainder != 0) {
                write(ZERO_RECORD, 0, RECORD_SIZE - remainder);
            }
            out.flush();
        }

        @Override
        public void close() throws IOException {
            finish();
        }
    }

}