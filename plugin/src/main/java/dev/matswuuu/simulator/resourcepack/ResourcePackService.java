package dev.matswuuu.simulator.resourcepack;

import dev.matswuuu.config.ConfigSupplier;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;

@Slf4j
public class ResourcePackService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ExecutorService executor;
    private final ConfigSupplier<ResourcePackConfig> configSupplier;

    public ResourcePackService(ExecutorService executor,
                               ConfigSupplier<ResourcePackConfig> resourcePackConfig) {
        this.executor = executor;
        this.configSupplier = resourcePackConfig;
        init(resourcePackConfig.get());
        resourcePackConfig.onReload(this::init);
    }

    private void init(ResourcePackConfig config) {
        executor.submit(() -> {
            String url = config.getUrl();
            if (StringUtils.isBlank(url)) return;

            log.info("Downloading resource pack from {}", url);

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<InputStream> response = httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofInputStream()
                );

                if (response.statusCode() / 100 != 2) {
                    response.body().close();
                    throw new IOException("HTTP " + response.statusCode());
                }

                try (InputStream stream = response.body()) {
                    String hash = DigestUtils.sha1Hex(stream);
                    config.setHash(hash);
                    log.info("Downloaded resource pack from {}. Hash: {}", url, hash);
                }

                MinecraftServer.SERVER.postToMainThread(() ->
                        Bukkit.getOnlinePlayers().forEach(this::setResourcePack));
            } catch (IOException | InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Failed to get resource pack hash", e);
            }
        });
    }

    public void setResourcePack(Player player) {
        ResourcePackConfig config = configSupplier.get();

        String url = config.getUrl();
        if (StringUtils.isBlank(url)) {
            log.warn("Resource pack URL is not set");
            return;
        }

        String hash = config.getHash();
        if (StringUtils.isBlank(hash)) {
            log.info("Resource pack hash is not ready yet");
            return;
        }

        player.setResourcePack(url, hash);
    }

}
