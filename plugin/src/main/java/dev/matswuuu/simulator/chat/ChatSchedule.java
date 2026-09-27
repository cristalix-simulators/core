package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.chat.config.AbstractMessage;
import dev.matswuuu.simulator.chat.config.ChatConfig;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Decides which configured messages are due to be sent. Holds no bukkit or network state so the
 * timing rules can be tested against an injected clock.
 *
 * <p>Scheduled messages are matched on the minute, per message, in the message own zone. A
 * message is due once per matching minute even when several checks land inside that minute.
 * Random messages are due once their interval has elapsed, and are picked uniformly at random
 * from the configured pool.
 */
class ChatSchedule {

    private static final long FIRST_CHECK = Long.MIN_VALUE;

    private final Map<String, LocalTime> lastScheduledFired = new HashMap<>();
    private final Random random = new Random();

    private long lastRandomSentAt = FIRST_CHECK;

    /**
     * @param config the current config, read on every check so a reload applies without a hook
     * @param clock resolves the current time for a zone
     * @return every scheduled message that is due now, in config iteration order
     */
    List<AbstractMessage> dueScheduledMessages(ChatConfig config, Function<ZoneId, LocalTime> clock) {
        List<AbstractMessage> due = new ArrayList<>();
        for (AbstractMessage message : config.getScheduledMessages()) {
            Set<LocalTime> times = message.getTimes();
            if (times == null || times.isEmpty()) {
                continue;
            }
            LocalTime now = clock.apply(message.getZone()).truncatedTo(ChronoUnit.MINUTES);
            if (!times.contains(now)) {
                continue;
            }
            if (now.equals(lastScheduledFired.put(message.getId(), now))) {
                continue;
            }
            due.add(message);
        }
        prune(lastScheduledFired, config.getScheduledMessages());
        return due;
    }

    /**
     * @param config the current config, read on every check so a reload applies without a hook
     * @param nowMillis current wall clock in milliseconds
     * @return the chosen random message when its interval elapsed, otherwise empty
     */
    Optional<AbstractMessage> dueRandomMessage(ChatConfig config, long nowMillis) {
        List<AbstractMessage> pool = new ArrayList<>(config.getRandomMessages());
        if (pool.isEmpty()) {
            return Optional.empty();
        }
        if (lastRandomSentAt == FIRST_CHECK) {
            lastRandomSentAt = nowMillis;
            return Optional.empty();
        }
        Duration interval = config.getRandomMessageInterval();
        if (nowMillis - lastRandomSentAt < interval.toMillis()) {
            return Optional.empty();
        }
        lastRandomSentAt = nowMillis;
        return Optional.of(pool.get(random.nextInt(pool.size())));
    }

    int trackedScheduledMessageCount() {
        return lastScheduledFired.size();
    }

    private static void prune(Map<String, LocalTime> tracked,
                              Set<AbstractMessage> configured) {
        Set<String> ids = configured.stream()
                .map(AbstractMessage::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        tracked.keySet().removeIf(id -> !ids.contains(id));
    }
}
