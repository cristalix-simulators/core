package dev.matswuuu.simulator.awakening;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.util.RarityUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.beam.GuardianBeam;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import gg.cristalix.wada.color.util.ColorUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class AwakeningService {

    private final VisualObjectService visualObjectService;
    private final ConfigSupplier<AwakeningConfig> awakeningConfig;

    public AwakeningService(VisualObjectService visualObjectService,
                            ConfigSupplier<AwakeningConfig> awakeningConfig) {
        this.visualObjectService = visualObjectService;
        this.awakeningConfig = awakeningConfig;
    }

    public void awake(SimulatorPlayer simulatorPlayer, IdentifiableGameObject gameObject) {
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
        BaseWorld map = simulatorWorld.getMap();

        AwakeningConfig config = awakeningConfig.get();
        WorldPoint targetPoint = map.requirePoint(config.getTargetObjectPoint());
        Stream<GuardianBeam> beams = map.getPoints(config.getBeamSourcePoint()).stream()
                .map(point -> {
                    GuardianBeam guardianBeam = new GuardianBeam(point.getAdjustedLocation());
//                    guardianBeam.addViewer(simulatorPlayer.getId());
                    guardianBeam.setColor(gameObject instanceof HasRarity hasRarity
                            ? RarityUtils.getColor(hasRarity.getRarity()) : config.getDefaultBeamColor());
                    guardianBeam.setEndPos(targetPoint.getAdjustedLocation());
                    guardianBeam.setScale(2);
                    return guardianBeam;
                });

        AwakeningTarget awakeningTarget = new AwakeningTarget(targetPoint.getAdjustedLocation());
//        awakeningTarget.addViewer(simulatorPlayer.getId());
        awakeningTarget.setDisplay(gameObject.getDisplay());
        visualObjectService.addVisualObjects(Stream.concat(Stream.of(awakeningTarget), beams).toList());

        log.info("Player {} awakened object {}", simulatorPlayer.getId(), gameObject.getId());
    }

}
