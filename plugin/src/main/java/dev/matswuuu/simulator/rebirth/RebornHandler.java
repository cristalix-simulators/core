package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;

public abstract class RebornHandler {

    public void onReborn(SimulatorPlayer simulatorPlayer,
                         RebirthLevelProperties rebirthLevel) {
        int rebirthPoints = rebirthLevel.getRebirthPoints();
        simulatorPlayer.setRebirthPoints(simulatorPlayer.getRebirthPoints() + rebirthPoints);

        NotificationService.send(simulatorPlayer, "§aВы получили %s очков перерождений".formatted(rebirthPoints));
    }

}
