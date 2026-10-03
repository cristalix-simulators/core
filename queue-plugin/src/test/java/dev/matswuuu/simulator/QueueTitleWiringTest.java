package dev.matswuuu.simulator;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Guards the wiring that puts {@code QueueConfig#titles} and {@code QueueState} on a player's
 * screen.
 *
 * <p>Source-level for the same reason as {@link QueueModuleInitOrderTest}: every class involved
 * reaches {@code Bukkit}, {@code CoreApi} or the commander statics, all of which are
 * {@code compileOnly} on this module, so none of them can be constructed from a test. The
 * resolution logic those classes hang off does not - that is
 * {@link QueueConfigTitleTest}'s job.
 */
class QueueTitleWiringTest {

    private static final String MAIN = "src/main/java/dev/matswuuu/simulator/";

    private static final String PLAYER_LISTENER = MAIN + "queue/listener/PlayerListener.java";
    private static final String SCHEDULE_COMMAND = MAIN + "queue/command/RestartScheduleCommand.java";
    private static final String CANCEL_COMMAND = MAIN + "queue/command/RestartCancelCommand.java";
    private static final String QUEUE_MODULE = MAIN + "QueueModule.java";
    private static final String TITLE_SERVICE = MAIN + "queue/QueueTitleService.java";

    @Test
    void joiningPlayerIsShownTheCurrentTitle() {
        String onPlayerJoin = body(PLAYER_LISTENER, "onPlayerJoin");

        assertTrue(onPlayerJoin.contains("titleService.apply(player)"),
                "PlayerListener.onPlayerJoin no longer shows the queue title to the player who"
                        + " joined. The title is the only thing telling a waiting player why they"
                        + " are standing in the queue, so without this the queue is a blank screen"
                        + " for everyone arriving after the last state change.");
    }

    @Test
    void scheduleCommandAcceptsAStatusATitleAndASubtitle() {
        String source = code(SCHEDULE_COMMAND);

        for (String declaration : new String[]{
                "StringArgument statusArgument",
                "StringArgument titleArgument",
                "FullStringArgument subtitleArgument"}) {
            assertTrue(source.contains(declaration),
                    "RestartScheduleCommand no longer declares '" + declaration + "', so the"
                            + " status/title/subtitle a caller passes cannot be read");
        }

        assertTrue(source.contains(
                        "setArguments(durationArgument, statusArgument, titleArgument, subtitleArgument)"),
                "RestartScheduleCommand no longer registers all four arguments. The commander only"
                        + " parses arguments that were passed to setArguments, so an argument"
                        + " declared but not registered is never read.");
    }

    @Test
    void scheduleCommandPushesTheTitleItWasGiven() {
        String onHandle = body(SCHEDULE_COMMAND, "onHandle");

        assertTrue(onHandle.contains("titleService.setStatus("),
                "RestartScheduleCommand.onHandle no longer updates the title state, so a title set"
                        + " through the command would never reach the players in the queue");
    }

    @Test
    void cancellingARestartDropsTheTitleThatNamedIt() {
        String onHandle = body(CANCEL_COMMAND, "onHandle");

        assertTrue(onHandle.contains("titleService.clear()"),
                "RestartCancelCommand.onHandle no longer clears the title state, so cancelling a"
                        + " restart leaves every waiting player staring at a screen announcing a"
                        + " restart that is no longer scheduled");
    }

    @Test
    void queueModuleBuildsTheTitleServiceAndInjectsItEverywhere() {
        String source = code(QUEUE_MODULE);

        assertTrue(source.contains("new QueueTitleService("),
                "QueueModule no longer constructs a QueueTitleService, so nothing owns the queue"
                        + " title state");
        for (String injection : new String[]{
                "new PlayerListener(plugin, queueService, titleService)",
                "new RestartCommand(restartService, titleService)"}) {
            assertTrue(source.contains(injection),
                    "QueueModule no longer registers '" + injection + "', so the title service is"
                            + " never reached from that entry point");
        }
    }

    @Test
    void titleServiceRebuildsItsStateOnConfigReload() {
        // Asserted over the whole class rather than a method body: the callback is registered from
        // the constructor, which JavaSource.methodBody does not match because it is not void.
        String source = code(TITLE_SERVICE);

        assertTrue(source.contains("onReload("),
                "QueueTitleService no longer registers an onReload callback. QueueState caches the"
                        + " resolved title, so without this the queue keeps showing text the config"
                        + " just dropped until the next restart is scheduled.");
        assertTrue(source.contains("refresh()"),
                "QueueTitleService no longer calls refresh() from its reload path, so reloading the"
                        + " config re-reads nothing");
    }

    @Test
    void titleServiceKeepsTheTitleOnScreenIndefinitely() {
        String apply = body(TITLE_SERVICE, "apply");

        assertTrue(apply.contains("sendTitle("),
                "QueueTitleService.apply no longer sends a title at all, so the queue never shows"
                        + " anything");
        assertTrue(apply.contains("STAY_TICKS"),
                "QueueTitleService.apply no longer passes STAY_TICKS to sendTitle, so the title"
                        + " uses some other duration that may not be a permanent one");

        // The stay time is what makes the title permanent, and it is a constant rather than an
        // argument, so the binding itself has to be asserted for the guard above to mean anything.
        assertTrue(code(TITLE_SERVICE).contains("STAY_TICKS = Integer.MAX_VALUE"),
                "QueueTitleService no longer binds STAY_TICKS to Integer.MAX_VALUE, so the title"
                        + " fades out on its own and the queue goes back to a blank screen.");
    }

    @Test
    void blankStateHidesTheTitleRatherThanSendingBlankText() {
        String apply = body(TITLE_SERVICE, "apply");

        assertTrue(apply.contains("resetTitle()"),
                "QueueTitleService.apply no longer hides the title when the state resolves to a"
                        + " blank one, so a queue with no 'default' key would push an empty title"
                        + " over the top of whatever the player was already looking at");
    }

    private static String code(String relative) {
        return JavaSource.stripCommentsAndLiterals(JavaSource.read(relative));
    }

    private static String body(String relative, String methodName) {
        try {
            return JavaSource.methodBody(code(relative), methodName);
        } catch (IllegalStateException e) {
            return fail(e.getMessage() + " (in " + relative + ")");
        }
    }

}