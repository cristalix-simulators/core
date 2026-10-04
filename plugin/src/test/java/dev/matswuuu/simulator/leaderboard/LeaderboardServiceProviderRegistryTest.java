package dev.matswuuu.simulator.leaderboard;

import dev.matswuuu.simulator.leaderboard.provider.PlayerDisplayNameLeaderboardDataProvider;
import dev.matswuuu.simulator.leaderboard.provider.PlayerStatisticsLeaderboardDataProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins that {@link LeaderboardService}'s provider registry refuses a second provider for a key.
 *
 * <p>Worth its own test because it is the one part of the service that is reachable without a running
 * server: {@code registerDataProvider} touches nothing but the registry map. Everything else the
 * service does needs a Wada board, a Bukkit {@code Player} or the server thread pool.
 *
 * <p>The failure matters because column resolution is by key. A column names a provider key and is
 * then rendered from whichever provider that key resolves to, so two providers sharing a key does not
 * raise an error anywhere else — it silently means the second registration wins for every column
 * configured to use that key, and the first provider's columns read as if that provider had never
 * been registered.
 */
class LeaderboardServiceProviderRegistryTest {

    /**
     * The second registration of a key is rejected, and the failure names the key.
     *
     * <p>The registry is exercised again afterwards on purpose: an implementation that poisoned the
     * map on the way to throwing — or one that returned early without recording anything — would leave
     * a service that cannot accept any provider at all, which reads as "the display name column stopped
     * working" much later than the actual mistake.
     *
     * <p>Both built-in keys are used for the duplicate so the message is checked against keys that
     * really occur in configuration: a key nobody would write is a key nobody has to debug.
     */
    @Test
    void rejectsASecondProviderForAKeyAlreadyRegistered() {
        LeaderboardService service = new LeaderboardService(LeaderboardTestFixture.emptyLeaderboardConfig());
        service.registerDataProvider(new LeaderboardTestFixture.FixedProvider(
                PlayerStatisticsLeaderboardDataProvider.KEY));
        service.registerDataProvider(new LeaderboardTestFixture.FixedProvider(
                PlayerDisplayNameLeaderboardDataProvider.KEY));

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> service.registerDataProvider(new LeaderboardTestFixture.FixedProvider(
                        PlayerStatisticsLeaderboardDataProvider.KEY)),
                "columns resolve by provider key, so two providers on one key silently decide every column "
                        + "configured with it rather than failing");

        assertTrue(thrown.getMessage().contains(PlayerStatisticsLeaderboardDataProvider.KEY),
                "the failure must name the key that collided, or a config with several providers cannot be "
                        + "debugged: " + thrown.getMessage());
        service.registerDataProvider(new LeaderboardTestFixture.FixedProvider("another_column"));
    }
}