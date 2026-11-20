package dev.matswuuu.simulator.resourcepack;

import dev.matswuuu.config.ConfigSupplier;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.LsRemoteCommand;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.NullProgressMonitor;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.FetchResult;
import org.eclipse.jgit.transport.FilterSpec;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.transport.Transport;
import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import ru.cristalix.core.SimpleResult;
import ru.cristalix.core.cdncache.ICdnCacheService;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class ResourcePackService {

    private static final String COMMIT_PLACEHOLDER = "%commit%";
    private static final int GIT_TIMEOUT_SECONDS = 10;
    private static final int MAX_DOWNLOAD_ATTEMPTS = 3;
    private static final Duration PURGE_TIMEOUT = Duration.ofSeconds(30);
    // The CDN drops purged copies with a delay, usually under a minute.
    private static final Duration RETRY_DELAY = Duration.ofSeconds(30);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ScheduledExecutorService executor;
    private final ICdnCacheService cdnCacheService;
    private final AtomicInteger generation = new AtomicInteger();

    private volatile ResolvedPack resolvedPack;

    public ResourcePackService(ScheduledExecutorService executor,
                               ICdnCacheService cdnCacheService,
                               ConfigSupplier<ResourcePackConfig> resourcePackConfig) {
        this.executor = executor;
        this.cdnCacheService = cdnCacheService;
        init(resourcePackConfig.get());
        resourcePackConfig.onReload(this::init);
    }

    private void init(ResourcePackConfig config) {
        int currentGeneration = generation.incrementAndGet();
        executor.submit(() -> {
            List<String> urls;
            try {
                urls = resolveUrls(config);
            } catch (Exception e) {
                log.error("Failed to resolve resource pack URL.", e);
                return;
            }

            if (urls.isEmpty()) {
                log.warn("Resource pack URL is not configured.");
                return;
            }

            load(urls, currentGeneration, 1);
        });
    }

    /**
     * Tries {@code urls} in order and uses the first one that downloads. When none of them
     * download, purges their CDN cache and retries.
     */
    private void load(List<String> urls, int loadGeneration, int attempt) {
        if (loadGeneration != generation.get()) return;

        HttpStatusException lastError = null;
        for (String url : urls) {
            try {
                log.info("Downloading resource pack. url={}, attempt={}", url, attempt);
                String hash = downloadHash(url);
                if (loadGeneration != generation.get()) return;

                resolvedPack = new ResolvedPack(url, hash);
                log.info("Downloaded resource pack. url={}, hash={}", url, hash);

                MinecraftServer.SERVER.postToMainThread(() ->
                        Bukkit.getOnlinePlayers().forEach(this::setResourcePack));
                return;
            } catch (HttpStatusException e) {
                lastError = e;
                log.warn("Failed to download resource pack. url={}, status={}, attempt={}",
                        url, e.getStatusCode(), attempt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Interrupted while loading resource pack. url={}", url, e);
                return;
            } catch (Exception e) {
                log.error("Failed to load resource pack. url={}", url, e);
                return;
            }
        }

        if (attempt >= MAX_DOWNLOAD_ATTEMPTS) {
            log.error("Failed to load resource pack. urls={}, attempt={}", urls, attempt, lastError);
            return;
        }

        log.warn("Failed to download resource pack, purging CDN cache. urls={}, attempt={}", urls, attempt);
        purgeAndRetry(urls, loadGeneration, attempt);
    }

    private void purgeAndRetry(List<String> urls, int loadGeneration, int attempt) {
        CompletableFuture<?>[] purges = urls.stream()
                .map(this::purge)
                .toArray(CompletableFuture[]::new);

        CompletableFuture.allOf(purges).whenComplete((ignored, error) ->
                executor.schedule(() -> load(urls, loadGeneration, attempt + 1),
                        RETRY_DELAY.toMillis(), TimeUnit.MILLISECONDS));
    }

    private CompletableFuture<Void> purge(String url) {
        CompletableFuture<SimpleResult> purge;
        try {
            purge = cdnCacheService.purge(url);
        } catch (RuntimeException e) {
            purge = CompletableFuture.failedFuture(e);
        }

        return purge.orTimeout(PURGE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                .handle((result, error) -> {
                    if (error != null) {
                        log.error("Failed to purge resource pack CDN cache. url={}", url, error);
                    } else if (result == null || !result.isSuccess()) {
                        log.error("Resource pack CDN cache purge rejected. url={}, reason={}",
                                url, result == null ? null : result.getErrorMessage());
                    } else {
                        log.info("Resource pack CDN cache purge accepted. url={}, retryDelay={}", url, RETRY_DELAY);
                    }
                    return null;
                });
    }

    private List<String> resolveUrls(ResourcePackConfig config) throws GitAPIException, IOException, URISyntaxException {
        String url = config.getUrl();
        if (StringUtils.isNotBlank(url)) return List.of(url);

        String template = config.getAutoRpUrl();
        if (StringUtils.isBlank(template) || StringUtils.isBlank(config.getAssetsGitUrl())) return List.of();

        int commitCount = Math.max(1, config.getAssetsCommitCount());
        List<String> commits = commitCount == 1
                ? List.of(fetchLatestCommit(config))
                : fetchLatestCommits(config, commitCount);

        return commits.stream()
                .map(commit -> template.replace(COMMIT_PLACEHOLDER, commit))
                .toList();
    }

    private String fetchLatestCommit(ResourcePackConfig config) throws GitAPIException {
        String gitUrl = config.getAssetsGitUrl();
        String branch = config.getAssetsGitBranch();

        LsRemoteCommand command = Git.lsRemoteRepository()
                .setRemote(gitUrl)
                .setHeads(true)
                .setTimeout(GIT_TIMEOUT_SECONDS);

        CredentialsProvider credentials = credentials(config);
        if (credentials != null) command.setCredentialsProvider(credentials);

        Map<String, Ref> refs = command.callAsMap();
        Ref ref = refs.get(Constants.R_HEADS + branch);
        if (ref == null) {
            throw new IllegalStateException("Branch '%s' not found in %s".formatted(branch, gitUrl));
        }

        ObjectId objectId = ref.getObjectId();
        String commit = objectId.name();
        log.info("Fetched latest assets commit. gitUrl={}, branch={}, commit={}", gitUrl, branch, commit);
        return commit;
    }

    /**
     * Returns up to {@code count} latest commits of the branch, newest first. Uses a shallow
     * fetch that skips trees and blobs, so only commit objects are downloaded.
     */
    private List<String> fetchLatestCommits(ResourcePackConfig config, int count)
            throws GitAPIException, IOException, URISyntaxException {
        String gitUrl = config.getAssetsGitUrl();
        String branch = config.getAssetsGitBranch();
        String ref = Constants.R_HEADS + branch;

        Path directory = Files.createTempDirectory("simulator-assets-");
        try (Git git = Git.init().setBare(true).setDirectory(directory.toFile()).call();
             Transport transport = Transport.open(git.getRepository(), new URIish(gitUrl))) {
            transport.setDepth(count);
            transport.setFilterSpec(FilterSpec.fromFilterLine("tree:0"));
            transport.setTimeout(GIT_TIMEOUT_SECONDS);

            CredentialsProvider credentials = credentials(config);
            if (credentials != null) transport.setCredentialsProvider(credentials);

            FetchResult result = transport.fetch(NullProgressMonitor.INSTANCE,
                    List.of(new RefSpec("+" + ref + ":" + ref)));
            Ref head = result.getAdvertisedRef(ref);
            if (head == null) {
                throw new IllegalStateException("Branch '%s' not found in %s".formatted(branch, gitUrl));
            }

            List<String> commits = new ArrayList<>(count);
            try (RevWalk walk = new RevWalk(git.getRepository())) {
                walk.markStart(walk.parseCommit(head.getObjectId()));
                for (RevCommit commit : walk) {
                    commits.add(commit.name());
                    if (commits.size() >= count) break;
                }
            }

            log.info("Fetched latest assets commits. gitUrl={}, branch={}, commits={}", gitUrl, branch, commits);
            return commits;
        } finally {
            FileUtils.deleteQuietly(directory.toFile());
        }
    }

    private static CredentialsProvider credentials(ResourcePackConfig config) {
        String username = config.getAssetsGitUsername();
        String password = config.getAssetsGitPassword();
        if (StringUtils.isBlank(username) && StringUtils.isBlank(password)) return null;

        return new UsernamePasswordCredentialsProvider(
                StringUtils.defaultString(username),
                StringUtils.defaultString(password)
        );
    }

    private String downloadHash(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<InputStream> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofInputStream()
        );

        try (InputStream stream = response.body()) {
            if (response.statusCode() / 100 != 2) {
                throw new HttpStatusException(response.statusCode());
            }
            return DigestUtils.sha1Hex(stream);
        }
    }

    public void setResourcePack(Player player) {
        ResolvedPack pack = resolvedPack;
        if (pack == null) {
            log.info("Resource pack is not ready yet.");
            return;
        }

        player.setResourcePack(pack.url(), pack.hash());
    }

    private record ResolvedPack(String url, String hash) {
    }

    @Getter
    private static final class HttpStatusException extends IOException {

        private final int statusCode;

        private HttpStatusException(int statusCode) {
            super("HTTP " + statusCode);
            this.statusCode = statusCode;
        }
    }

}
