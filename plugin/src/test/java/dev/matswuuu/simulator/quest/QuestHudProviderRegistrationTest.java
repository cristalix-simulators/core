package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.hud.HudService;
import dev.matswuuu.simulator.quest.payload.QuestHudPayload;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the contract the HUD registration in {@code SimulatorModule} binds to.
 *
 * <p>This is deliberately a reflection test, not a behavioural one. The wiring cannot be exercised
 * here: {@code SimulatorModule} is a Spring-less construction-time class with no injectable seam, and
 * {@code QuestHudProvider#snapshot} needs a live {@code SimulatorPlayer} backed by a real quest store
 * and a {@code Bukkit} world. The repo has no mocking library and this port does not add one, so the
 * reachable surface is the shape of the API the lambda resolves against.
 *
 * <p>Actual selection behaviour - which quests are available, requirement ordering, progress clamping
 * - is covered behaviourally in {@link QuestHudProviderTest}. That is the real coverage; this class
 * exists so that a silent change to the key or the signature fails the build instead of the runtime.
 */
class QuestHudProviderRegistrationTest {

    /**
     * The literal is the wire contract, not an implementation detail: it is the id the server keys its
     * provider by and the id the client looks its updater up under, and
     * {@code dev.matswuuu.simulator.element.HudService} throws
     * {@code IllegalStateException("No hud updater found for " + id)} for any id it does not know.
     * Renaming it here while an older client is deployed would therefore turn every {@code
     * sim:update-hud} payload into a client-side throw rather than a compile error. It is deliberately
     * not {@code sim:}-prefixed, unlike {@code QuestMenuPayload.OPEN_MENU}.
     */
    @Test
    void key_isTheSharedRegistryLiteral() {
        assertEquals("quest-hud", QuestHudPayload.KEY);
    }

    /**
     * The exact shape the lambda in {@code SimulatorModule} targets: public, one {@code SimulatorPlayer}
     * argument, returning the shared payload type. A widened parameter or an {@code Object} return would
     * still let that lambda compile while moving the deserialised value's type - which is exactly what
     * the client half of this pair does not re-check.
     */
    @Test
    void snapshot_isPublicAndTakesOnlyASimulatorPlayer() throws Exception {
        Method snapshot = QuestHudProvider.class.getMethod("snapshot", SimulatorPlayer.class);

        assertTrue(Modifier.isPublic(snapshot.getModifiers()));
        assertSame(QuestHudPayload.class, snapshot.getReturnType());
        assertArrayEquals(new Class<?>[]{SimulatorPlayer.class}, snapshot.getParameterTypes());
    }

    /**
     * Asserted by erasure, matching how {@code HudService} actually stores the provider: it wraps the
     * call in {@code providers.put(id, simulatorPlayer -> provider.apply((T) simulatorPlayer))}, where
     * the map value type is {@code Function<SimulatorPlayer, ?>}. {@code Function} rather than
     * {@code Class} is the honest parameter type here - {@code T} is a method-level type variable and
     * cannot be recovered from the class file.
     */
    @Test
    void registerDataProvider_isPublicAndTakesAnIdAndAFunction() throws Exception {
        Method register = HudService.class.getMethod("registerDataProvider", String.class, Function.class);

        assertTrue(Modifier.isPublic(register.getModifiers()));
        assertSame(void.class, register.getReturnType());
        assertArrayEquals(new Class<?>[]{String.class, Function.class}, register.getParameterTypes());
    }

}