package dev.matswuuu.simulator;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Guards the Bukkit registration of {@code TalkWithNpcRequirementListener}.
 *
 * <p>The class implements two unrelated interfaces: {@code RequirementListener}, which only
 * reaches {@code RequirementService} and never sees Bukkit events, and Bukkit's {@code Listener},
 * whose {@code @EventHandler onEvent(PlayerFlexibleNpcInteractEvent)} does all the real work -
 * it opens the dialog and credits the requirement. Registering it with
 * {@code requirementService.registerListener(...)} alone wires only the first half, so the
 * handler silently never fires and every {@code talk-with-npc} requirement is permanently
 * stuck at zero with no error anywhere. That is exactly the state this repository shipped in:
 * commit c95d13e deleted the old {@code registerEvents(new TalkWithNpcInteractListener(...))}
 * line and never replaced it, and the requirement kept a handler and a listener while being
 * unreachable.
 *
 * <p>This is a source-level check rather than a behavioural one on purpose: the handler needs
 * {@code PlayerFlexibleNpcInteractEvent}, a live {@code Player} and a Wada {@code FlexibleNPC},
 * and {@code bukkit-api}/{@code diamondpaper} are {@code compileOnly} on this module's
 * classpath, so the class cannot be exercised from a test without dragging the server API and
 * its shaded Jackson onto the test runtime.
 */
class TalkWithNpcListenerRegistrationTest {

    private static final Path SIMULATOR_MODULE =
            Path.of("src/main/java/dev/matswuuu/simulator/SimulatorModule.java");

    /**
     * Body of a no-arg method declared in SimulatorModule. Anchored on the {@code void}
     * declaration rather than on a bare name, because a javadoc cross-reference to the same
     * method appears earlier in the file and its braces would otherwise be mistaken for the
     * end of the body.
     */
    private static String methodBody(String source, String name) {
        Matcher declaration = Pattern
                .compile("void\\s+" + name + "\\s*\\(\\s*\\)")
                .matcher(source);
        if (!declaration.find()) {
            fail("SimulatorModule no longer declares void " + name + "()");
        }
        int opened = source.indexOf('{', declaration.end());
        int depth = 0;
        for (int i = opened; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(opened, i + 1);
            }
        }
        return source.substring(opened);
    }

    private static String readSimulatorModule() {
        try {
            return Files.readString(SIMULATOR_MODULE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void talkWithNpcListenerIsRegisteredAsABukkitListener() {
        // given
        String source = readSimulatorModule();

        // when
        String registerEventListeners = methodBody(source, "registerEventListeners");

        // then
        boolean registered = Pattern
                .compile("registerEvents\\(\\s*talkWithNpcRequirementListener\\b")
                .matcher(registerEventListeners)
                .find();
        assertTrue(registered,
                "registerEventListeners() must pass talkWithNpcRequirementListener to "
                        + "pluginManager.registerEvents(...). Registering it only with "
                        + "requirementService leaves its @EventHandler unwired, so talk-with-npc "
                        + "requirements never complete.");
    }

    @Test
    void talkWithNpcListenerFieldIsAssignedBeforeRegisterEventListenersRuns() {
        // given
        String source = readSimulatorModule();

        // when / then: assigned in preInit, which AbstractModule.init() runs first
        boolean assigned = Pattern
                .compile("this\\s*\\.\\s*talkWithNpcRequirementListener\\s*=")
                .matcher(methodBody(source, "preInit"))
                .find();
        assertTrue(assigned,
                "preInit() must assign this.talkWithNpcRequirementListener, otherwise "
                        + "registerEventListeners() dereferences null at startup.");
    }

}
