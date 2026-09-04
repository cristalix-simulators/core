package dev.matswuuu.simulator.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.menu.payload.ShowMenuErrorPayload;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Slf4j
public class MenuService {

    private final MessageService messageService;

    public MenuService(MessageService messageService) {
        this.messageService = messageService;
    }

    public void showError(SimulatorPlayer simulatorPlayer,
                          String reason,
                          String errorMessage) {
        if (StringUtils.isBlank(errorMessage)) return;

        var payload = new ShowMenuErrorPayload(reason, errorMessage);
        messageService.send(simulatorPlayer.getPlayer(), "sim:menu-error", payload);
    }

    public void showError(SimulatorPlayer simulatorPlayer, String errorMessage) {
        showError(simulatorPlayer, null, errorMessage);
    }

    public CompletableFuture<Boolean> handleError(SimulatorPlayer simulatorPlayer, CompletableFuture<?> future) {
        return future.handle((_, e) -> {
            if (e instanceof MenuException menuException) {
                showError(simulatorPlayer, menuException.getMessage());
                return false;
            } else if (e instanceof CompletionException completionException &&
                    completionException.getCause() instanceof MenuException menuException) {
                showError(simulatorPlayer, menuException.getMessage());
                return false;
            } else if (e != null) {
                log.error("Unexpected error. playerId={}", simulatorPlayer.getId(), e);
                return false;
            } else {
                return true;
            }
        });
    }

}
