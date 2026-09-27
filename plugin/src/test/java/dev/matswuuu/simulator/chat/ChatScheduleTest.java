package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.chat.config.AbstractMessage;
import dev.matswuuu.simulator.chat.config.ChatConfig;
import dev.matswuuu.simulator.chat.config.NotificationMessage;
import gg.cristalix.wada.color.Color;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatScheduleTest {

    private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
    private static final ZoneId KALININGRAD = ZoneId.of("Europe/Kaliningrad");

    private static final LocalTime NOON = LocalTime.of(12, 0);
    private static final long MINUTE = 60_000L;

    private static NotificationMessage message(String id, LocalTime... times) {
        NotificationMessage message = new NotificationMessage();
        message.setId(id);
        message.setZone(MOSCOW);
        message.setTimes(Set.of(times));
        message.setText("text-" + id);
        message.setColor(new Color(0.0, 1.0, 0.0));
        return message;
    }

    private static ChatConfig config(List<AbstractMessage> scheduled,
                                     List<AbstractMessage> random,
                                     Duration interval) {
        ChatConfig config = new ChatConfig();
        config.setScheduledMessages(Set.copyOf(scheduled));
        config.setRandomMessages(Set.copyOf(random));
        config.setRandomMessageInterval(interval);
        return config;
    }

    private static ChatConfig config(List<AbstractMessage> scheduled, List<AbstractMessage> random) {
        return config(scheduled, random, Duration.ofMinutes(10));
    }

    private static List<String> ids(List<AbstractMessage> messages) {
        return messages.stream().map(AbstractMessage::getId).collect(Collectors.toList());
    }

    @Test
    @DisplayName("a scheduled message is due when the clock reaches one of its times")
    void scheduledMessageIsDueWhenTimeMatches() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, zone -> NOON);

        // then
        assertEquals(List.of("daily"), ids(due));
    }

    @Test
    @DisplayName("a scheduled message is not due while the clock is elsewhere")
    void scheduledMessageIsNotDueWhenTimeDiffers() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, zone -> NOON.plusMinutes(5));

        // then
        assertTrue(due.isEmpty(), due.toString());
    }

    @Test
    @DisplayName("a scheduled message matches the whole matching minute, not just its start")
    void scheduledMessageMatchesTheWholeMatchingMinute() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());

        // when / then - the minute has not started yet
        assertTrue(schedule.dueScheduledMessages(config, zone -> NOON.minusSeconds(1)).isEmpty());
        // within the matching minute, however late the check runs
        assertEquals(List.of("daily"), ids(schedule.dueScheduledMessages(config, zone -> NOON.plusSeconds(59))));
    }

    @Test
    @DisplayName("a scheduled message is due only once inside the same minute")
    void scheduledMessageIsDueOncePerMinute() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());

        // when
        List<AbstractMessage> first = schedule.dueScheduledMessages(config, zone -> NOON);
        List<AbstractMessage> second = schedule.dueScheduledMessages(config, zone -> NOON);
        List<AbstractMessage> third = schedule.dueScheduledMessages(config, zone -> NOON);

        // then
        assertEquals(List.of("daily"), ids(first));
        assertTrue(second.isEmpty(), second.toString());
        assertTrue(third.isEmpty(), third.toString());
    }

    @Test
    @DisplayName("a scheduled message is due again in a later matching minute")
    void scheduledMessageIsDueAgainNextMatchingMinute() {
        // given
        LocalTime evening = LocalTime.of(20, 0);
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON, evening)), List.of());

        // when
        List<AbstractMessage> first = schedule.dueScheduledMessages(config, zone -> NOON);
        List<AbstractMessage> second = schedule.dueScheduledMessages(config, zone -> evening);

        // then
        assertEquals(List.of("daily"), ids(first));
        assertEquals(List.of("daily"), ids(second));
    }

    @Test
    @DisplayName("a scheduled message without times is never due")
    void scheduledMessageWithoutTimesIsNeverDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("never", new LocalTime[0])), List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, zone -> NOON);

        // then
        assertTrue(due.isEmpty(), due.toString());
    }

    @Test
    @DisplayName("each scheduled message is matched against its own zone")
    void eachScheduledMessageIsMatchedAgainstItsOwnZone() {
        // given - the clock is noon in Kaliningrad, so Moscow is already 13:00
        Map<ZoneId, LocalTime> perZone = Map.of(MOSCOW, LocalTime.of(13, 0), KALININGRAD, NOON);
        Function<ZoneId, LocalTime> clock = perZone::get;
        NotificationMessage moscow = message("moscow", NOON);
        NotificationMessage kaliningrad = message("kaliningrad", NOON);
        kaliningrad.setZone(KALININGRAD);
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(moscow, kaliningrad), List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, clock);

        // then
        assertEquals(List.of("kaliningrad"), ids(due));
    }

    @Test
    @DisplayName("several scheduled messages due at once are all returned")
    void severalScheduledMessagesDueAtOnceAreAllReturned() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(
                List.of(message("a", NOON), message("b", NOON, LocalTime.of(12, 30))),
                List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, zone -> NOON);

        // then
        assertEquals(2, due.size());
        assertTrue(ids(due).containsAll(List.of("a", "b")));
    }

    @Test
    @DisplayName("a random message is not due before the first interval has passed")
    void randomMessageIsNotDueBeforeFirstInterval() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("tip")));

        // when
        Optional<AbstractMessage> due = schedule.dueRandomMessage(config, 1_000_000L);

        // then
        assertTrue(due.isEmpty());
    }

    @Test
    @DisplayName("a random message is due once the interval has passed")
    void randomMessageIsDueAfterInterval() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("tip")), Duration.ofMinutes(10));
        schedule.dueRandomMessage(config, 0L);

        // when
        Optional<AbstractMessage> due = schedule.dueRandomMessage(config, Duration.ofMinutes(10).toMillis());

        // then
        assertEquals("tip", due.orElseThrow().getId());
    }

    @Test
    @DisplayName("a random message is not due before the interval has passed")
    void randomMessageIsNotDueBeforeInterval() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("tip")), Duration.ofMinutes(10));
        schedule.dueRandomMessage(config, 0L);

        // when
        Optional<AbstractMessage> due = schedule.dueRandomMessage(config, Duration.ofMinutes(9).toMillis());

        // then
        assertTrue(due.isEmpty());
    }

    @Test
    @DisplayName("a random message is due again one interval after the last send")
    void randomMessageIsDueAgainAfterAnotherInterval() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("tip")), Duration.ofMinutes(10));
        schedule.dueRandomMessage(config, 0L);

        // when
        Optional<AbstractMessage> first = schedule.dueRandomMessage(config, Duration.ofMinutes(10).toMillis());
        Optional<AbstractMessage> tooSoon = schedule.dueRandomMessage(config, Duration.ofMinutes(15).toMillis());
        Optional<AbstractMessage> second = schedule.dueRandomMessage(config, Duration.ofMinutes(20).toMillis());

        // then
        assertTrue(first.isPresent());
        assertTrue(tooSoon.isEmpty());
        assertTrue(second.isPresent());
    }

    @Test
    @DisplayName("a single entry random pool always yields that entry")
    void singleEntryRandomPoolAlwaysYieldsThatEntry() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("only")), Duration.ofMinutes(10));

        // when - a check every ten minutes, twenty times
        List<String> picked = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            schedule.dueRandomMessage(config, i * Duration.ofMinutes(10).toMillis());
            Optional<AbstractMessage> due = schedule.dueRandomMessage(config, (i + 1) * Duration.ofMinutes(10).toMillis());
            due.ifPresent(message -> picked.add(message.getId()));
        }

        // then
        assertEquals(20, picked.size());
        assertTrue(picked.stream().allMatch("only"::equals), picked.toString());
    }

    @Test
    @DisplayName("an empty random pool is never due")
    void emptyRandomPoolIsNeverDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of());

        // when / then
        assertTrue(schedule.dueRandomMessage(config, 0L).isEmpty());
        assertTrue(schedule.dueRandomMessage(config, Duration.ofDays(30).toMillis()).isEmpty());
    }

    @Test
    @DisplayName("a random message is always picked from the configured pool")
    void randomMessageIsAlwaysPickedFromThePool() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("a"), message("b"), message("c")),
                Duration.ofSeconds(1));

        // when
        Set<String> picked = java.util.stream.LongStream.range(0, 30)
                .mapToObj(i -> schedule.dueRandomMessage(config, i * 2_000L))
                .flatMap(Optional::stream)
                .map(AbstractMessage::getId)
                .collect(Collectors.toSet());

        // then
        assertEquals(Set.of("a", "b", "c"), picked);
    }

    @Test
    @DisplayName("a shortened interval is honoured on the next check")
    void shortenedIntervalIsHonouredOnTheNextCheck() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        schedule.dueRandomMessage(config(List.of(), List.of(message("tip"))), 0L);

        // when - config reloaded with a one minute interval
        ChatConfig reloaded = config(List.of(), List.of(message("tip")), Duration.ofMinutes(1));
        Optional<AbstractMessage> due = schedule.dueRandomMessage(reloaded, MINUTE);

        // then
        assertTrue(due.isPresent());
    }

    @Test
    @DisplayName("a removed scheduled message stops being due")
    void removedScheduledMessageStopsBeingDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        schedule.dueScheduledMessages(config(List.of(message("daily", NOON)), List.of()), zone -> NOON);

        // when - config reloaded without the message
        List<AbstractMessage> due = schedule.dueScheduledMessages(
                config(List.of(message("other", NOON)), List.of()), zone -> NOON);

        // then
        assertEquals(List.of("other"), ids(due));
    }

    @Test
    @DisplayName("due tracking does not grow for messages that left the config")
    void dueTrackingIsBoundedByTheConfiguredMessages() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        List<AbstractMessage> many = java.util.stream.IntStream.range(0, 50)
                .mapToObj(i -> message("m" + i, NOON))
                .collect(Collectors.toList());
        schedule.dueScheduledMessages(config(many, List.of()), zone -> NOON);

        // when - config shrinks to one message
        List<AbstractMessage> due = schedule.dueScheduledMessages(
                config(List.of(message("m0", NOON)), List.of()), zone -> NOON);

        // then
        assertTrue(due.isEmpty(), "m0 already fired this minute, so nothing is due");
        assertEquals(1, schedule.trackedScheduledMessageCount());
    }
}
