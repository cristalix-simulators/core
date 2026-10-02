package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * One test, for the one thing about the HUD registration that the compiler does not already guarantee.
 *
 * <p>Everything else here is deliberately absent. {@code QuestHudPayload.KEY}'s literal is already pinned
 * by {@code QuestHudPayloadTest#key_isStableAcrossTheWire} in {@code commons}; {@code Modifier.isPublic}
 * assertions are vacuous after {@code Class#getMethod}, which throws {@code NoSuchMethodException} for a
 * non-public method before any assertion runs; and the shape of {@code HudService} is enforced at
 * {@code SimulatorModule}'s call site, since {@code :plugin:compileJava} fails if that method is renamed or
 * reshaped.
 */
class QuestHudProviderRegistrationTest {

    /**
     * {@code HudService.registerDataProvider} is {@code <T extends SimulatorPlayer> registerDataProvider(
     * String, Function<T, ?>)} and stores {@code simulatorPlayer -> provider.apply((T) simulatorPlayer)} —
     * an unchecked cast that resolves at the call site through inference on the lambda. So narrowing this
     * parameter to a {@code SimulatorPlayer} subtype would not fail to compile: {@code T} would simply
     * infer to that subtype, the cast would stay silent, and every poll would then throw
     * {@code ClassCastException} when the provider is handed some other player implementation.
     *
     * <p>This is the one assertion in the file that can fail without a compiler error, which is why the
     * file exists and why it is this short.
     */
    @Test
    void snapshot_takesASimulatorPlayerAndNotASubtype() throws Exception {
        Method snapshot = QuestHudProvider.class.getMethod("snapshot", SimulatorPlayer.class);

        assertArrayEquals(new Class<?>[]{SimulatorPlayer.class}, snapshot.getParameterTypes());
    }

}
