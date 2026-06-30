package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;

import java.util.Collection;
import java.util.Map;

public class GameResourceService {

    public boolean hasEnoughResources(SimulatorPlayer simulatorPlayer,
                                      Map<String, ? extends Number> resources) {
        for (var e : resources.entrySet()) {
            String resourceName = e.getKey();
            double count = e.getValue().doubleValue();
            GameResource playerResource = simulatorPlayer.getResource(resourceName);
            if (playerResource == null) return false;
            if (playerResource.getValue().lessThan(count)) return false;
        }
        return true;
    }

    public boolean hasEnoughResources(SimulatorPlayer simulatorPlayer,
                                      Collection<GameResource> resources) {
        for (GameResource resource : resources) {
            String resourceName = resource.getName();
            BigNumber count = resource.getValue();
            GameResource playerResource = simulatorPlayer.getResource(resourceName);
            if (playerResource == null) return false;
            if (playerResource.getValue().lessThan(count)) return false;
        }

        return true;
    }

    public void giveResources(SimulatorPlayer simulatorPlayer,
                              Map<String, ? extends Number> resources) {
        for (var e : resources.entrySet()) {
            String resourceName = e.getKey();
            double count = e.getValue().doubleValue();
            simulatorPlayer.addResource(resourceName, count);
        }
    }

    public void giveResources(SimulatorPlayer simulatorPlayer,
                              Collection<GameResource> resources) {
        for (GameResource resource : resources) {
            String resourceName = resource.getName();
            BigNumber count = resource.getValue();
            simulatorPlayer.addResource(resourceName, count);
        }
    }

    public void takeResources(SimulatorPlayer simulatorPlayer,
                              Map<String, ? extends Number> resources) {
        for (var e : resources.entrySet()) {
            String resourceName = e.getKey();
            double count = e.getValue().doubleValue();
            simulatorPlayer.addResource(resourceName, -count);
        }
    }

    public void takeResources(SimulatorPlayer simulatorPlayer,
                              Collection<GameResource> resources) {
        for (GameResource resource : resources) {
            String resourceName = resource.getName();
            BigNumber count = resource.getValue();
            simulatorPlayer.subtractResource(resourceName, count);
        }
    }

}
