package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.requirement.config.LocationRequirement;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.patharrow.data.PathArrow;
import gg.cristalix.wada.component.waypointarrow.data.WaypointArrow;
import gg.cristalix.wada.component.worldmarker.data.WorldMarker;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

public class LocationRequirementStageHandler implements GuideStageHandler<SimulatorPlayer> {

    private final Map<UUID, StageVisuals> visualsByPlayer = new HashMap<>();
    private final Map<Class<?>, TargetProvider<?>> targetProviders = new HashMap<>();

    public <T extends LocationRequirement> void registerTargetProvider(Class<T> requirementType,
                                                                       TargetProvider<T> targetProvider) {
        targetProviders.put(requirementType, targetProvider);
    }

    @Override
    public void onStageStarted(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        clearVisuals(simulatorPlayer);

        Player player = simulatorPlayer.getPlayer();
        StageVisuals visuals = new StageVisuals();
        List<Requirement> requirements = stage.getRequirements().stream()
                .map(GuideRequirement::getRequirement)
                .toList();
        for (Requirement requirement : requirements) {
            if (!(requirement instanceof LocationRequirement locationRequirement)) {
                continue;
            }

            Location target = getTargetLocation(requirement, locationRequirement);
            if (locationRequirement.isShowPathArrow()) {
                PathArrow pathArrow = PathArrow.builder()
                        .endLocation(target)
                        .color(Palette.YELLOW)
                        .build();
                Wada.get().getPathArrowManager().show(pathArrow, player);
                visuals.getPathArrows().add(pathArrow);
            }
            if (locationRequirement.isShowMarker()) {
                WorldMarker marker = WorldMarker.builder()
                        .location(target)
                        .emoji("\uE1F0")
                        .color(Palette.YELLOW)
                        .ownerName(stage.getDisplayName())
                        .hideDistanceThreshold(4)
                        .build();
                Wada.get().getWorldMarkerManager().show(marker, player);
                visuals.getMarkers().add(marker);
            }
            if (locationRequirement.isShowWaypointArrow()) {
                WaypointArrow waypointArrow = WaypointArrow.builder()
                        .location(target)
                        .purpose(stage.getDisplayName())
                        .build();
                Wada.get().getWaypointArrowManager().show(waypointArrow, player);
                visuals.getWaypointArrows().add(waypointArrow);
            }
        }
        visualsByPlayer.put(simulatorPlayer.getId(), visuals);
    }

    @Override
    public void onStageFinished(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        clearVisuals(simulatorPlayer);
    }

    @Override
    public void onPlayerQuit(SimulatorPlayer simulatorPlayer) {
        visualsByPlayer.remove(simulatorPlayer.getId());
    }

    @SuppressWarnings({"unchecked"})
    private Location getTargetLocation(Requirement requirement,
                                       LocationRequirement locationRequirement) {
        TargetProvider<?> targetProvider = targetProviders.get(requirement.getClass());
        if (targetProvider == null) {
            throw new IllegalStateException(
                    "No TargetProvider was registered for %s".formatted(requirement.getClass()));
        }
        return ((TargetProvider<LocationRequirement>) targetProvider).getTargetLocation(locationRequirement);
    }

    private void clearVisuals(SimulatorPlayer simulatorPlayer) {
        StageVisuals visuals = visualsByPlayer.remove(simulatorPlayer.getId());
        if (visuals == null) {
            return;
        }

        Player player = simulatorPlayer.getPlayer();
        if (player == null) {
            return;
        }

        for (PathArrow pathArrow : visuals.getPathArrows()) {
            Wada.get().getPathArrowManager().remove(pathArrow, player);
        }
        for (WorldMarker marker : visuals.getMarkers()) {
            Wada.get().getWorldMarkerManager().remove(marker, player);
        }
        for (WaypointArrow waypointArrow : visuals.getWaypointArrows()) {
            Wada.get().getWaypointArrowManager().remove(waypointArrow, player);
        }
    }

    @Getter
    private static class StageVisuals {

        private final List<PathArrow> pathArrows = new ArrayList<>();
        private final List<WorldMarker> markers = new ArrayList<>();
        private final List<WaypointArrow> waypointArrows = new ArrayList<>();

    }

}
