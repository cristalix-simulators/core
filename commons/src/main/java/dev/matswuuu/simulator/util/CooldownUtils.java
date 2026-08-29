package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@UtilityClass
public class CooldownUtils {

    private final Map<String, Long> cooldownMap = new HashMap<>();

    private void clear(String id) {
        long time = cooldownMap.getOrDefault(id, 0L);
        long now = System.currentTimeMillis();
        if (now > time || now - time > TimeUnit.MINUTES.toMillis(5)) {
            cooldownMap.remove(id);
        }
    }

    public void setOnCooldown(String id, long cooldown, TimeUnit timeUnit) {
        cooldownMap.put(id, System.currentTimeMillis() + timeUnit.toMillis(cooldown));
    }

    public void setOnCooldown(String id, long cooldown) {
        setOnCooldown(id, cooldown, TimeUnit.MILLISECONDS);
    }

    public boolean isOnCooldown(String id) {
        clear(id);
        return cooldownMap.getOrDefault(id, 0L) > System.currentTimeMillis();
    }

    public void execute(String id, Runnable runnable, long cooldown, TimeUnit timeUnit) {
        if (isOnCooldown(id)) return;

        runnable.run();
        setOnCooldown(id, cooldown, timeUnit);
    }

    public void execute(String id, Runnable runnable, long cooldown) {
        execute(id, runnable, cooldown, TimeUnit.MILLISECONDS);
    }

}
