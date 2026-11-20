package dev.matswuuu.simulator;

import dev.matswuuu.simulator.base.BaseServiceApp;
import dev.matswuuu.simulator.base.ServiceContext;
import dev.matswuuu.simulator.storage.CdnCachePurgeService;
import ru.cristalix.core.cdncache.CdnCacheService;
import ru.cristalix.core.cdncache.ICdnCacheService;

import java.time.Duration;
import java.util.List;

public class StorageApp extends BaseServiceApp {

    private static final Duration PURGE_TIMEOUT = Duration.ofSeconds(30);

    private CdnCachePurgeService cdnCachePurgeService;

    @Override
    public void initServices(ServiceContext context) {
        ICdnCacheService cdnCacheService = new CdnCacheService(context.getSocketClient());
        context.getCoreApi().registerService(ICdnCacheService.class, cdnCacheService);

        this.cdnCachePurgeService = new CdnCachePurgeService(cdnCacheService, PURGE_TIMEOUT);
    }

    public boolean purge(List<String> urls) {
        return cdnCachePurgeService.purge(urls);
    }
}
