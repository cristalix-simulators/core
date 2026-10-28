package dev.matswuuu.simulator.storage;

import org.junit.jupiter.api.Test;
import ru.cristalix.core.SimpleResult;
import ru.cristalix.core.cdncache.ICdnCacheService;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CdnCachePurgeServiceTest {

    private static final List<String> URLS = List.of(
            "https://storage.c7x.dev/bedwars/config.json",
            "https://storage.c7x.dev/bedwars/icons/"
    );

    @Test
    void acceptedPurgeSucceedsAndSendsUrlsUnchanged() {
        StubCdnCacheService cdn = new StubCdnCacheService(
                () -> CompletableFuture.completedFuture(new SimpleResult(true, null)));

        assertTrue(service(cdn).purge(URLS));
        assertEquals(List.of(URLS), cdn.purged);
        assertEquals(0, cdn.forcePurges);
    }

    @Test
    void rejectedPurgeFails() {
        StubCdnCacheService cdn = new StubCdnCacheService(
                () -> CompletableFuture.completedFuture(new SimpleResult(false, "Домен не разрешён")));

        assertFalse(service(cdn).purge(URLS));
    }

    @Test
    void missingResultFails() {
        StubCdnCacheService cdn = new StubCdnCacheService(() -> CompletableFuture.completedFuture(null));

        assertFalse(service(cdn).purge(URLS));
    }

    @Test
    void exceptionallyCompletedPurgeFails() {
        StubCdnCacheService cdn = new StubCdnCacheService(
                () -> CompletableFuture.failedFuture(new IllegalStateException("socket closed")));

        assertFalse(service(cdn).purge(URLS));
    }

    @Test
    void unansweredPurgeTimesOut() {
        StubCdnCacheService cdn = new StubCdnCacheService(CompletableFuture::new);

        assertFalse(new CdnCachePurgeService(cdn, Duration.ofMillis(50)).purge(URLS));
    }

    @Test
    void synchronousThrowFails() {
        StubCdnCacheService cdn = new StubCdnCacheService(() -> {
            throw new IllegalArgumentException("Urls is empty");
        });

        assertFalse(service(cdn).purge(URLS));
    }

    private static CdnCachePurgeService service(ICdnCacheService cdn) {
        return new CdnCachePurgeService(cdn, Duration.ofSeconds(5));
    }

    private static final class StubCdnCacheService implements ICdnCacheService {

        private final Supplier<CompletableFuture<SimpleResult>> response;
        private final List<List<String>> purged = new ArrayList<>();
        private int forcePurges;

        private StubCdnCacheService(Supplier<CompletableFuture<SimpleResult>> response) {
            this.response = response;
        }

        @Override
        public CompletableFuture<SimpleResult> purge(Collection<String> urls) {
            purged.add(List.copyOf(urls));
            return response.get();
        }

        @Override
        public CompletableFuture<SimpleResult> forcePurge(Collection<String> urls) {
            forcePurges++;
            return response.get();
        }
    }
}
