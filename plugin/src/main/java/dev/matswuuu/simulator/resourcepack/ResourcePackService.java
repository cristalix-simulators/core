package dev.matswuuu.simulator.resourcepack;

import dev.matswuuu.config.ConfigSupplier;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.LsRemoteCommand;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;

@Slf4j
public class ResourcePackService {

    private static final String COMMIT_PLACEHOLDER = "%commit%";
    private static final int GIT_TIMEOUT_SECONDS = 10;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ExecutorService executor;

    private volatile ResolvedPack resolvedPack;

    public ResourcePackService(ExecutorService executor,
                               ConfigSupplier<ResourcePackConfig> resourcePackConfig) {
        this.executor = executor;
        init(resourcePackConfig.get());
        resourcePackConfig.onReload(this::init);
    }

    private void init(ResourcePackConfig config) {
        executor.submit(() -> {
            try {
                String url = resolveUrl(config);
                if (StringUtils.isBlank(url)) {
                    log.warn("Resource pack URL is not configured.");
                    return;
                }

                log.info("Downloading resource pack. url={}", url);
                String hash = downloadHash(url);
                resolvedPack = new ResolvedPack(url, hash);
                log.info("Downloaded resource pack. url={}, hash={}", url, hash);

                MinecraftServer.SERVER.postToMainThread(() ->
                        Bukkit.getOnlinePlayers().forEach(this::setResourcePack));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Interrupted while loading resource pack.", e);
            } catch (Exception e) {
                log.error("Failed to load resource pack.", e);
            }
        });
    }

    private String resolveUrl(ResourcePackConfig config) throws GitAPIException {
        String url = config.getUrl();
        if (StringUtils.isNotBlank(url)) return url;

        String template = config.getAutoRpUrl();
        if (StringUtils.isBlank(template) || StringUtils.isBlank(config.getAssetsGitUrl())) return null;

        String commit = fetchLatestCommit(config);
        return template.replace(COMMIT_PLACEHOLDER, commit);
    }

    private String fetchLatestCommit(ResourcePackConfig config) throws GitAPIException {
        String gitUrl = config.getAssetsGitUrl();
        String branch = config.getAssetsGitBranch();

        LsRemoteCommand command = Git.lsRemoteRepository()
                .setRemote(gitUrl)
                .setHeads(true)
                .setTimeout(GIT_TIMEOUT_SECONDS);

        String username = config.getAssetsGitUsername();
        String password = config.getAssetsGitPassword();
        if (StringUtils.isNotBlank(username) || StringUtils.isNotBlank(password)) {
            command.setCredentialsProvider(new UsernamePasswordCredentialsProvider(
                    StringUtils.defaultString(username),
                    StringUtils.defaultString(password)
            ));
        }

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
                throw new IOException("HTTP " + response.statusCode());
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

}
