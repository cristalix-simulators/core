package dev.matswuuu.simulator.logging;

import org.apache.logging.log4j.Level;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LokiConfigTest {

    private static Optional<LokiConfig> resolve(Map<String, String> env) {
        return LokiConfig.fromEnvironment("sim", env::get);
    }

    @Test
    @DisplayName("a missing LOKI_URL disables shipping instead of failing the boot")
    void missingUrlIsEmpty() {
        assertTrue(resolve(Map.of()).isEmpty());
        assertTrue(resolve(Map.of("LOKI_URL", "   ")).isEmpty());
        assertTrue(resolve(Map.of("LOKI_TOKEN", "secret")).isEmpty(), "a token alone must not enable it");
    }

    @Test
    @DisplayName("appends the push path, tolerating a URL that already carries it")
    void resolvesPushPath() {
        assertEquals("http://loki:3100/loki/api/v1/push",
                resolve(Map.of("LOKI_URL", "http://loki:3100")).orElseThrow().pushUri().toString());
        assertEquals("http://loki:3100/loki/api/v1/push",
                resolve(Map.of("LOKI_URL", "http://loki:3100/")).orElseThrow().pushUri().toString());
        assertEquals("https://logs.example.net/loki/api/v1/push",
                resolve(Map.of("LOKI_URL", "https://logs.example.net/loki/api/v1/push"))
                        .orElseThrow().pushUri().toString());
    }

    @Test
    @DisplayName("reads tenant, credentials and the app label")
    void readsOptionalFields() {
        LokiConfig config = resolve(Map.of(
                "LOKI_URL", "http://loki:3100",
                "LOKI_USER", "instance",
                "LOKI_TOKEN", "policy-token",
                "LOKI_TENANT", "tenant-a")).orElseThrow();
        assertEquals("tenant-a", config.tenantId());
        assertTrue(config.hasCredentials());
        assertEquals("sim", config.appLabel(), "falls back to the simulator namespace");
    }

    @Test
    @DisplayName("a lone user or token never produces a half-filled credential pair")
    void credentialsNeedBothHalves() {
        assertFalse(resolve(Map.of("LOKI_URL", "http://l", "LOKI_USER", "u")).orElseThrow().hasCredentials());
        assertFalse(resolve(Map.of("LOKI_URL", "http://l", "LOKI_TOKEN", "t")).orElseThrow().hasCredentials());
    }

    @Test
    @DisplayName("an unusable URL is empty rather than a hard failure")
    void unusableUrlIsEmpty() {
        assertTrue(resolve(Map.of("LOKI_URL", "http://loki:3100/loki api/v1/push")).isEmpty());
    }

    @Test
    @DisplayName("the min level defaults to INFO and rejects nonsense")
    void parsesMinLevel() {
        assertEquals(Level.INFO, resolve(Map.of("LOKI_URL", "http://l")).orElseThrow().minLevel());
        assertEquals(Level.WARN, resolve(Map.of("LOKI_URL", "http://l", "LOKI_MIN_LEVEL", "warn"))
                .orElseThrow().minLevel());
        assertEquals(Level.ERROR, resolve(Map.of("LOKI_URL", "http://l", "LOKI_MIN_LEVEL", " ERROR "))
                .orElseThrow().minLevel());
        assertEquals(Level.INFO, resolve(Map.of("LOKI_URL", "http://l", "LOKI_MIN_LEVEL", "bogus"))
                .orElseThrow().minLevel());
    }

    @Test
    @DisplayName("an explicit LOKI_APP wins over the namespace")
    void appLabelPrefersEnv() {
        assertEquals("custom", resolve(Map.of("LOKI_URL", "http://l", "LOKI_APP", "custom"))
                .orElseThrow().appLabel());
    }

    @Test
    @DisplayName("toString never leaks the token, and blank values become null")
    void doesNotLeakSecrets() {
        LokiConfig config = resolve(Map.of(
                "LOKI_URL", "http://loki:3100",
                "LOKI_USER", "instance",
                "LOKI_TOKEN", "super-secret-value",
                "LOKI_TENANT", "tenant-a")).orElseThrow();
        assertFalse(config.toString().contains("super-secret-value"));
        assertTrue(config.toString().contains("<set>"));
        assertNull(resolve(Map.of("LOKI_URL", "http://l", "LOKI_TENANT", " ")).orElseThrow().tenantId());
    }
}
