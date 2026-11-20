package dev.matswuuu.simulator.storage;

import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.SimpleResult;
import ru.cristalix.core.cdncache.ICdnCacheService;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@Slf4j
public class CdnCachePurgeService {

    private final ICdnCacheService cdnCacheService;
    private final Duration timeout;

    public CdnCachePurgeService(ICdnCacheService cdnCacheService, Duration timeout) {
        this.cdnCacheService = cdnCacheService;
        this.timeout = timeout;
    }

    /**
     * Blocks until the core accepts or rejects the batch. Acceptance only means the URLs were queued: the CDN
     * itself drops the cached copies with a delay, usually under a minute.
     */
    public boolean purge(List<String> urls) {
        log.info("Requesting CDN cache purge. urls={}", urls);

        SimpleResult result;
        try {
            result = cdnCacheService.purge(urls)
                    .orTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                    .join();
        } catch (CompletionException e) {
            log.error("Failed to purge CDN cache. urls={}, timeout={}", urls, timeout, e.getCause());
            return false;
        } catch (RuntimeException e) {
            log.error("Failed to request CDN cache purge. urls={}", urls, e);
            return false;
        }

        if (result == null) {
            log.error("CDN cache purge returned no result. urls={}", urls);
            return false;
        }
        if (!result.isSuccess()) {
            log.error("CDN cache purge rejected. urls={}, reason={}", urls, result.getErrorMessage());
            return false;
        }

        log.info("CDN cache purge accepted. urls={}", urls);
        return true;
    }
}
