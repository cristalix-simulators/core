package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Map;

public class GameResourceService {

    public boolean hasEnoughResources(SimulatorPlayer simulatorPlayer, Map<String, Long> resources) {
        for (var e : resources.entrySet()) {
            String resourceName = e.getKey();
            long count = e.getValue();
            GameResource playerResource = simulatorPlayer.getResource(resourceName);
            if (playerResource == null) return false;
            if (playerResource.getValue() < count) return false;
        }
        return true;
    }

    public void giveResources(SimulatorPlayer simulatorPlayer, Map<String, Long> resources) {
        for (var e : resources.entrySet()) {
            String resourceName = e.getKey();
            long count = e.getValue();
            simulatorPlayer.addResource(resourceName, count);
        }
    }

    public void takeResources(SimulatorPlayer simulatorPlayer, Map<String, Long> resources) {
        for (var e : resources.entrySet()) {
            String resourceName = e.getKey();
            long count = e.getValue();
            simulatorPlayer.addResource(resourceName, -count);
        }
    }

}
