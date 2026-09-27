package dev.matswuuu.simulator.chat;

import dev.matswuuu.simulator.chat.config.AbstractMessage;
import dev.matswuuu.simulator.chat.config.ChatConfig;
import dev.matswuuu.simulator.chat.config.NotificationMessage;
import gg.cristalix.wada.color.Color;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatScheduleTest {

    private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    private static final LocalDate DAY_ONE = LocalDate.of(2026, 5, 1);
    private static final LocalDate DAY_TWO = LocalDate.of(2026, 5, 2);
    private static final LocalTime NOON = LocalTime.of(12, 0);

    private static final long TEN_MINUTES_NANOS = Duration.ofMinutes(10).toNanos();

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
        config.setScheduledMessages(scheduled == null ? null : Set.copyOf(scheduled));
        config.setRandomMessages(random == null ? null : Set.copyOf(random));
        config.setRandomMessageInterval(interval);
        return config;
    }

    private static ChatConfig config(List<AbstractMessage> scheduled, List<AbstractMessage> random) {
        return config(scheduled, random, Duration.ofMinutes(10));
    }

    private static ZonedDateTime at(LocalDate date, LocalTime time, ZoneId zone) {
        return ZonedDateTime.of(date, time, zone);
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
        Function<ZoneId, ZonedDateTime> clock = zone -> at(DAY_ONE, NOON, MOSCOW);

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, clock);

        // then
        assertEquals(List.of("daily"), ids(due));
    }

    @Test
    @DisplayName("a scheduled message is not due while the clock is elsewhere")
    void scheduledMessageIsNotDueWhenTimeDiffers() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());
        Function<ZoneId, ZonedDateTime> clock = zone -> at(DAY_ONE, NOON.plusMinutes(5), MOSCOW);

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, clock);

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
        assertTrue(schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, NOON.minusSeconds(1), MOSCOW)).isEmpty());
        // within the matching minute, however late the check runs
        assertEquals(List.of("daily"),
                ids(schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, NOON.plusSeconds(59), MOSCOW))));
    }

    @Test
    @DisplayName("a scheduled message is due only once inside the same minute")
    void scheduledMessageIsDueOncePerMinute() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());
        Function<ZoneId, ZonedDateTime> clock = zone -> at(DAY_ONE, NOON, MOSCOW);

        // when
        List<AbstractMessage> first = schedule.dueScheduledMessages(config, clock);
        List<AbstractMessage> second = schedule.dueScheduledMessages(config, clock);
        List<AbstractMessage> third = schedule.dueScheduledMessages(config, clock);

        // then
        assertEquals(List.of("daily"), ids(first));
        assertTrue(second.isEmpty(), second.toString());
        assertTrue(third.isEmpty(), third.toString());
    }

    @Test
    @DisplayName("a scheduled message is due again in a later matching minute of the same day")
    void scheduledMessageIsDueAgainInLaterMatchingMinute() {
        // given
        LocalTime evening = LocalTime.of(20, 0);
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON, evening)), List.of());

        // when
        List<AbstractMessage> first = schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, NOON, MOSCOW));
        List<AbstractMessage> second = schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, evening, MOSCOW));

        // then
        assertEquals(List.of("daily"), ids(first));
        assertEquals(List.of("daily"), ids(second));
    }

    @Test
    @DisplayName("a daily scheduled message is due again the next day")
    void dailyScheduledMessageIsDueAgainNextDay() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("daily", NOON)), List.of());
        Function<ZoneId, ZonedDateTime> clock = zone -> at(DAY_ONE, NOON, MOSCOW);

        // when
        List<AbstractMessage> first = schedule.dueScheduledMessages(config, clock);
        List<AbstractMessage> second = schedule.dueScheduledMessages(config, zone -> at(DAY_TWO, NOON, MOSCOW));
        List<AbstractMessage> third = schedule.dueScheduledMessages(config, zone -> at(DAY_TWO.plusDays(1), NOON, MOSCOW));

        // then
        assertEquals(List.of("daily"), ids(first));
        assertEquals(List.of("daily"), ids(second), "the next day must fire again");
        assertEquals(List.of("daily"), ids(third), "and the day after that");
    }

    @Test
    @DisplayName("a scheduled message is due again on a later day after its zone changed on reload")
    void scheduledMessageIsDueAgainAfterZoneChangedOnReload() {
        // given - fires today in Moscow
        NotificationMessage message = message("zoned", NOON);
        ChatSchedule schedule = new ChatSchedule();
        schedule.dueScheduledMessages(config(List.of(message), List.of()), zone -> at(DAY_ONE, NOON, MOSCOW));

        // when - the same id moves to a zone that is an hour behind
        NotificationMessage moved = message("zoned", NOON);
        moved.setZone(BERLIN);
        List<AbstractMessage> sameLocalMinute = schedule.dueScheduledMessages(config(List.of(moved), List.of()),
                zone -> at(DAY_ONE, NOON, BERLIN));
        List<AbstractMessage> nextDay = schedule.dueScheduledMessages(config(List.of(moved), List.of()),
                zone -> at(DAY_TWO, NOON, BERLIN));

        // then - the zone change must not permanently kill the message
        assertTrue(sameLocalMinute.isEmpty(), "the same local minute already fired");
        assertEquals(List.of("zoned"), ids(nextDay), "the next day must fire in the new zone");
    }

    @Test
    @DisplayName("a time repeated by a dst fall back fires only once")
    void timeRepeatedByDstFallBackFiresOnlyOnce() {
        // given - 02:30 happens twice on this date in Berlin
        LocalDate dstEnd = LocalDate.of(2026, 10, 25);
        LocalTime repeated = LocalTime.of(2, 30);
        LocalDateTime ambiguous = LocalDateTime.of(dstEnd, repeated);
        List<ZoneOffset> offsets = BERLIN.getRules().getValidOffsets(ambiguous);
        assertEquals(2, offsets.size(), "the fixture must be an ambiguous local time");
        ZonedDateTime firstOccurrence = ZonedDateTime.ofLocal(ambiguous, BERLIN, offsets.get(0));
        ZonedDateTime secondOccurrence = ZonedDateTime.ofLocal(ambiguous, BERLIN, offsets.get(1));
        assertTrue(firstOccurrence.toInstant().isBefore(secondOccurrence.toInstant()),
                "the fixture must resolve to two distinct instants an hour apart");
        ChatSchedule schedule = new ChatSchedule();
        NotificationMessage message = message("dst", repeated);
        message.setZone(BERLIN);
        ChatConfig config = config(List.of(message), List.of());

        // when
        List<AbstractMessage> first = schedule.dueScheduledMessages(config, zone -> firstOccurrence);
        List<AbstractMessage> second = schedule.dueScheduledMessages(config, zone -> secondOccurrence);

        // then
        assertEquals(List.of("dst"), ids(first));
        assertTrue(second.isEmpty(), "the repeated local hour must not announce twice: " + second);
    }

    @Test
    @DisplayName("a scheduled message without times is never due")
    void scheduledMessageWithoutTimesIsNeverDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message("never", new LocalTime[0])), List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, NOON, MOSCOW));

        // then
        assertTrue(due.isEmpty(), due.toString());
    }

    @Test
    @DisplayName("a scheduled message with null times is never due")
    void scheduledMessageWithNullTimesIsNeverDue() {
        // given
        NotificationMessage message = message("null-times", NOON);
        message.setTimes(null);
        ChatSchedule schedule = new ChatSchedule();

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(
                config(List.of(message), List.of()), zone -> at(DAY_ONE, NOON, MOSCOW));

        // then
        assertTrue(due.isEmpty(), due.toString());
    }

    @Test
    @DisplayName("each scheduled message is matched against its own zone")
    void eachScheduledMessageIsMatchedAgainstItsOwnZone() {
        // given - one instant, and Moscow is an hour ahead of Berlin in May
        ZonedDateTime instant = ZonedDateTime.of(DAY_ONE, LocalTime.of(10, 0), ZoneOffset.UTC);
        NotificationMessage moscow = message("moscow", NOON);
        NotificationMessage berlin = message("berlin", NOON);
        berlin.setZone(BERLIN);
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(moscow, berlin), List.of());

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config,
                zone -> instant.withZoneSameInstant(zone));

        // then
        assertEquals(List.of("berlin"), ids(due), "12:00 in Berlin is 13:00 in Moscow at that instant");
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
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, NOON, MOSCOW));

        // then
        assertEquals(2, due.size());
        assertTrue(ids(due).containsAll(List.of("a", "b")));
    }

    @Test
    @DisplayName("a null scheduled message set is treated as nothing due")
    void nullScheduledMessageSetIsTreatedAsNothingDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(null, List.of());

        // when / then
        assertTrue(schedule.dueScheduledMessages(config, zone -> at(DAY_ONE, NOON, MOSCOW)).isEmpty());
    }

    @Test
    @DisplayName("a scheduled message with a null zone is skipped instead of throwing")
    void scheduledMessageWithNullZoneIsSkipped() {
        // given - the clock resolves through the zone, exactly like ZonedDateTime.now does
        NotificationMessage message = message("null-zone", NOON);
        message.setZone(null);
        NotificationMessage healthy = message("healthy", NOON);
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(message, healthy), List.of());
        Function<ZoneId, ZonedDateTime> clock = zone -> at(DAY_ONE, NOON, zone);

        // when
        List<AbstractMessage> due = schedule.dueScheduledMessages(config, clock);

        // then - the broken entry is dropped, the healthy one still fires
        assertEquals(List.of("healthy"), ids(due));
    }

    @Test
    @DisplayName("the first random check only arms the timer")
    void firstRandomCheckOnlyArmsTheTimer() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("tip")), Duration.ofSeconds(1));

        // when - the very first call is at t=0, so an interval of one second has not elapsed
        Optional<AbstractMessage> first = schedule.dueRandomMessage(config, 0L);
        Optional<AbstractMessage> second = schedule.dueRandomMessage(config, Duration.ofSeconds(1).toNanos());

        // then
        assertTrue(first.isEmpty(), "the first call must only arm the timer");
        assertTrue(second.isPresent(), "one second later the message is due");
    }

    @Test
    @DisplayName("a random message is not due before the first interval has passed")
    void randomMessageIsNotDueBeforeFirstInterval() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), List.of(message("tip")));

        // when
        Optional<AbstractMessage> due = schedule.dueRandomMessage(config, 1_000_000_000L);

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
        Optional<AbstractMessage> due = schedule.dueRandomMessage(config, TEN_MINUTES_NANOS);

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
        Optional<AbstractMessage> due = schedule.dueRandomMessage(config, Duration.ofMinutes(9).toNanos());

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
        Optional<AbstractMessage> first = schedule.dueRandomMessage(config, TEN_MINUTES_NANOS);
        Optional<AbstractMessage> tooSoon = schedule.dueRandomMessage(config, Duration.ofMinutes(15).toNanos());
        Optional<AbstractMessage> second = schedule.dueRandomMessage(config, Duration.ofMinutes(20).toNanos());

        // then
        assertTrue(first.isPresent());
        assertTrue(tooSoon.isEmpty());
        assertTrue(second.isPresent());
    }

    @Test
    @DisplayName("a single entry random pool always yields that entry")
    void singleEntryRandomPoolAlwaysYieldsThatEntry() {
        // given
        ChatSchedule schedule = new ChatSchedule(new Random(1));
        ChatConfig config = config(List.of(), List.of(message("only")), Duration.ofMinutes(10));

        // when - a check every ten minutes, twenty times
        List<String> picked = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            schedule.dueRandomMessage(config, i * TEN_MINUTES_NANOS);
            schedule.dueRandomMessage(config, (i + 1) * TEN_MINUTES_NANOS)
                    .ifPresent(message -> picked.add(message.getId()));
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
        assertTrue(schedule.dueRandomMessage(config, Duration.ofDays(30).toNanos()).isEmpty());
    }

    @Test
    @DisplayName("a null random pool is never due")
    void nullRandomPoolIsNeverDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig config = config(List.of(), null);

        // when / then
        assertTrue(schedule.dueRandomMessage(config, 0L).isEmpty());
        assertTrue(schedule.dueRandomMessage(config, Duration.ofDays(30).toNanos()).isEmpty());
    }

    @Test
    @DisplayName("a null or non positive interval is never due")
    void nullOrNonPositiveIntervalIsNeverDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        ChatConfig nullInterval = config(List.of(), List.of(message("tip")), null);
        ChatConfig zeroInterval = config(List.of(), List.of(message("tip")), Duration.ZERO);
        ChatConfig negativeInterval = config(List.of(), List.of(message("tip")), Duration.ofSeconds(-5));

        // when / then
        schedule.dueRandomMessage(nullInterval, 0L);
        assertTrue(schedule.dueRandomMessage(nullInterval, TEN_MINUTES_NANOS).isEmpty(), "null interval");
        assertTrue(schedule.dueRandomMessage(zeroInterval, TEN_MINUTES_NANOS).isEmpty(), "zero interval");
        assertTrue(schedule.dueRandomMessage(negativeInterval, TEN_MINUTES_NANOS).isEmpty(), "negative interval");
    }

    @Test
    @DisplayName("a random message is picked roughly uniformly from the pool")
    void randomMessageIsPickedRoughlyUniformlyFromThePool() {
        // given
        ChatSchedule schedule = new ChatSchedule(new Random(42));
        ChatConfig config = config(List.of(), List.of(message("a"), message("b"), message("c")),
                Duration.ofSeconds(1));

        // when - the first call only arms the timer, then 600 draws, one per two seconds
        schedule.dueRandomMessage(config, 0L);
        List<String> picked = IntStream.range(0, 600)
                .mapToObj(i -> schedule.dueRandomMessage(config, (2L * i + 2) * Duration.ofSeconds(1).toNanos()))
                .flatMap(Optional::stream)
                .map(AbstractMessage::getId)
                .toList();

        // then
        assertEquals(600, picked.size());
        assertTrue(picked.stream().allMatch(Set.of("a", "b", "c")::contains), "picked outside the pool");
        for (String id : List.of("a", "b", "c")) {
            long count = picked.stream().filter(id::equals).count();
            assertTrue(count > 120 && count < 280, "uneven distribution for " + id + ": " + count);
        }
    }

    @Test
    @DisplayName("a shortened interval is honoured on the next check")
    void shortenedIntervalIsHonouredOnTheNextCheck() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        schedule.dueRandomMessage(config(List.of(), List.of(message("tip"))), 0L);

        // when - config reloaded with a one minute interval
        ChatConfig reloaded = config(List.of(), List.of(message("tip")), Duration.ofMinutes(1));
        Optional<AbstractMessage> due = schedule.dueRandomMessage(reloaded, Duration.ofMinutes(1).toNanos());

        // then
        assertTrue(due.isPresent());
    }

    @Test
    @DisplayName("a removed scheduled message stops being due")
    void removedScheduledMessageStopsBeingDue() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        schedule.dueScheduledMessages(config(List.of(message("daily", NOON)), List.of()),
                zone -> at(DAY_ONE, NOON, MOSCOW));

        // when - config reloaded without the message
        List<AbstractMessage> due = schedule.dueScheduledMessages(
                config(List.of(message("other", NOON)), List.of()), zone -> at(DAY_ONE, NOON, MOSCOW));

        // then
        assertEquals(List.of("other"), ids(due));
    }

    @Test
    @DisplayName("due tracking does not grow for messages that left the config")
    void dueTrackingIsBoundedByTheConfiguredMessages() {
        // given
        ChatSchedule schedule = new ChatSchedule();
        List<AbstractMessage> many = IntStream.range(0, 50)
                .mapToObj(i -> message("m" + i, NOON))
                .collect(Collectors.toList());
        schedule.dueScheduledMessages(config(many, List.of()), zone -> at(DAY_ONE, NOON, MOSCOW));

        // when - config shrinks to one message
        List<AbstractMessage> due = schedule.dueScheduledMessages(
                config(List.of(message("m0", NOON)), List.of()), zone -> at(DAY_ONE, NOON, MOSCOW));

        // then
        assertTrue(due.isEmpty(), "m0 already fired this minute, so nothing is due");
        assertEquals(1, schedule.trackedScheduledMessageCount());
    }
}
