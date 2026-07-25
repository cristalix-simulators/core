package dev.matswuuu.simulator.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.menu.payload.ShowMenuErrorPayload;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import org.apache.commons.lang3.StringUtils;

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

}
