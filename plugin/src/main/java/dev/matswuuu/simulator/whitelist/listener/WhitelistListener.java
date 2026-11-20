package dev.matswuuu.simulator.whitelist.listener;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.whitelist.WhitelistService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.event.Listener;
import ru.cristalix.core.EventBus;
import ru.cristalix.core.event.AccountEvent;
import ru.cristalix.core.permissions.IPermissionContext;
import ru.cristalix.core.permissions.IPermissionService;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
public class WhitelistListener implements Listener {

    /**
     * CoreAPI reads {@code AccountEvent.Load#isCancelled} once, synchronously, on the line right
     * after {@code EventBus#post} returns, and disallows the login there. This handler runs inside
     * that same call stack, so the verdict must exist before it returns - a continuation runs on a
     * socket thread afterwards and cancels an event nobody reads again, which let every player in
     * regardless of the whitelist. AccountEvent.Load is posted from AsyncPlayerPreLoginEvent, the
     * one phase where blocking is expected, so the permission context is awaited here instead.
     */
    private static final long CONTEXT_TIMEOUT_SECONDS = 5;

    public WhitelistListener(WhitelistService whitelistService,
                             IPermissionService permissionService,
                             EventBus<Class<?>> bus) {
        bus.register(this, AccountEvent.Load.class, (event, _) -> {
            if (event.isCancelled()) {
                return;
            }

            UUID playerId = event.getUuid();
            try {
                IPermissionContext context = permissionService.getPermissionContext(playerId)
                        .get(CONTEXT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (!whitelistService.isAllowed(context)) {
                    log.info("Whitelist check denied login. playerId={}, reason=not-whitelisted", playerId);
                    event.setCancelled(true);
                    event.setCancelReason(SimulatorI18n.of(SimulatorI18n.WHITELIST_LOGIN_DENIED));
                } else {
                    log.info("Whitelist check passed. playerId={}", playerId);
                }
            } catch (TimeoutException e) {
                // Split out of the generic catch below: a slow Core API round-trip is not a crash,
                // and error-level would page whoever watches the log for real faults.
                log.warn("Timed out while checking whitelist state. playerId={}, timeoutSeconds={}",
                        playerId, CONTEXT_TIMEOUT_SECONDS, e);
                event.setCancelled(true);
                event.setCancelReason(SimulatorI18n.of(SimulatorI18n.WHITELIST_CHECK_FAILED));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Interrupted while checking whitelist state. playerId={}", playerId, e);
                event.setCancelled(true);
                event.setCancelReason(SimulatorI18n.of(SimulatorI18n.WHITELIST_CHECK_FAILED));
            } catch (Exception e) {
                // Deliberately broader than the declared throws: hasPermission rethrows the
                // checked exceptions of its own socket round-trip, and anything escaping into
                // EventBus#post is logged and swallowed, which would leave the login unguarded.
                log.error("Failed to check whitelist state. playerId={}", playerId, e);
                event.setCancelled(true);
                event.setCancelReason(SimulatorI18n.of(SimulatorI18n.WHITELIST_CHECK_FAILED));
            }
        // Priority 99, not 101: EventBus dispatches in DESCENDING priority and CoreAPI registers
        // its own permission loader on AccountEvent.Load at 100. Running after it means the context
        // is already in PermissionService's map, so the blocking get() above resolves from cache
        // instead of paying a socket round-trip on every login.
        }, 99);
    }

}
