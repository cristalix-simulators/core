package dev.matswuuu.simulator.base;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ru.cristalix.core.CoreApi;
import ru.cristalix.core.IPlatform;
import ru.cristalix.core.IPlatformScheduler;
import ru.cristalix.core.IPropertiesContainer;
import ru.cristalix.core.realm.IRealmService;

import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertSame;

class BaseServiceAppRealmInitTest {

    private final BaseServiceApp app = new BaseServiceApp() {
        @Override
        public void initServices(ServiceContext context) {
        }
    };

    @AfterEach
    void cleanCoreApi() {
        try {
            CoreApi.get().unregisterService(IRealmService.class);
        } catch (IllegalStateException ignored) {
        }
    }

    @Test
    void realmServiceIsReusedInsteadOfRegisteredTwice() {
        CoreApi coreApi = CoreApi.get();
        coreApi.init(testPlatform());
        IRealmService registered = registryStub(IRealmService.class);
        coreApi.registerService(IRealmService.class, registered);

        ServiceContext context = new ServiceContext(
                new ScheduledThreadPoolExecutor(0, Thread.ofVirtual().factory()),
                coreApi, null, null);

        assertSame(registered, app.initRealmService(context));
        assertSame(registered, app.initRealmService(context));
    }

    private IPlatform testPlatform() {
        return new IPlatform() {
            @Override
            public Logger getRootLogger() {
                return Logger.getLogger("test");
            }

            @Override
            public CompletableFuture<String> getNameByUuid(UUID uuid) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public CompletableFuture<UUID> getUuidByName(String name) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public IPlatformScheduler getScheduler() {
                return null;
            }

            @Override
            public InetSocketAddress getBindAddress() {
                return null;
            }

            @Override
            public boolean shouldTrustBindHost() {
                return false;
            }

            @Override
            public boolean isPresent(Object key) {
                return false;
            }

            @Override
            public IPropertiesContainer setProperty(Object key, Object value) {
                return this;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T property(Object key) {
                return null;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T property(Object key, T def) {
                return def;
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T property(Object key, java.util.function.Supplier<T> def) {
                return def.get();
            }
        };
    }

    private <T> T registryStub(Class<T> serviceInterface) {
        return serviceInterface.cast(Proxy.newProxyInstance(
                serviceInterface.getClassLoader(),
                new Class<?>[]{serviceInterface},
                (proxy, method, args) -> null));
    }
}
