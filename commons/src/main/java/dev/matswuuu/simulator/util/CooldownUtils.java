package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

@UtilityClass
public class CooldownUtils {

    private final ConcurrentMap<String, Entry> cooldownMap = new ConcurrentHashMap<>();
    private final long ttlMillis = TimeUnit.MINUTES.toMillis(5);
    private final long cleanupIntervalMillis = TimeUnit.MINUTES.toMillis(1);

    private volatile long lastCleanupMillis = System.currentTimeMillis();

    public void setOnCooldown(String id, long cooldown, TimeUnit timeUnit) {
        cooldownMap.put(id, new Entry(System.currentTimeMillis() + timeUnit.toMillis(cooldown), System.currentTimeMillis()));
        maybeCleanUp();
    }

    public void setOnCooldown(String id, long cooldown) {
        setOnCooldown(id, cooldown, TimeUnit.MILLISECONDS);
    }

    public boolean isOnCooldown(String id) {
        Entry entry = cooldownMap.get(id);
        if (entry == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - entry.writeTimeMillis >= ttlMillis || now >= entry.expiryMillis) {
            cooldownMap.remove(id, entry);
            return false;
        }
        return true;
    }

    public void execute(String id, Runnable runnable, long cooldown, TimeUnit timeUnit) {
        if (isOnCooldown(id)) return;

        runnable.run();
        setOnCooldown(id, cooldown, timeUnit);
    }

    public void execute(String id, Runnable runnable, long cooldown) {
        execute(id, runnable, cooldown, TimeUnit.MILLISECONDS);
    }

    private void maybeCleanUp() {
        long now = System.currentTimeMillis();
        if (now - lastCleanupMillis >= cleanupIntervalMillis) {
            cleanUp(now);
        }
    }

    private void cleanUp(long now) {
        for (String key : cooldownMap.keySet()) {
            Entry entry = cooldownMap.get(key);
            if (entry != null && (now - entry.writeTimeMillis >= ttlMillis || now >= entry.expiryMillis)) {
                cooldownMap.remove(key, entry);
            }
        }
        lastCleanupMillis = now;
    }

    private static final class Entry {

        private final long expiryMillis;
        private final long writeTimeMillis;

        private Entry(long expiryMillis, long writeTimeMillis) {
            this.expiryMillis = expiryMillis;
            this.writeTimeMillis = writeTimeMillis;
        }

    }

}
