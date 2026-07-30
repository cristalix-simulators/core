package dev.matswuuu.simulator.awakening;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.RarityUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.beam.GuardianBeam;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.color.util.ColorUtil;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.EntityArmorStand;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class AwakeningService {

    private final VisualObjectService visualObjectService;
    private final Plugin plugin;
    private final ConfigSupplier<AwakeningConfig> awakeningConfig;

    public AwakeningService(VisualObjectService visualObjectService,
                            Plugin plugin,
                            ConfigSupplier<AwakeningConfig> awakeningConfig) {
        this.visualObjectService = visualObjectService;
        this.plugin = plugin;
        this.awakeningConfig = awakeningConfig;
    }

    private void run(Runnable action, Duration delay) {
        Bukkit.getScheduler().runTaskLater(plugin, action, delay.toMillis() / 50);
    }

    public void awake(SimulatorPlayer simulatorPlayer, IdentifiableGameObject gameObject) {
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
        BaseWorld map = simulatorWorld.getMap();

        AwakeningConfig config = awakeningConfig.get();
        WorldPoint targetPoint = map.requirePoint(config.getTargetObjectPoint());
        Stream<GuardianBeam> beams = map.getPoints(config.getBeamSourcePoint()).stream()
                .map(point -> {
                    Color color = gameObject instanceof HasRarity hasRarity
                            ? RarityUtils.getColor(hasRarity.getRarity()) : config.getDefaultBeamColor();

                    GuardianBeam guardianBeam = new GuardianBeam(point.getAdjustedLocation());
                    guardianBeam.addViewer(simulatorPlayer.getId());
                    guardianBeam.setColorOverrides(Map.of(
                            0, Palette.WHITE,
                            1500, color
                    ));
                    guardianBeam.setEndPos(targetPoint.getAdjustedLocation());
                    guardianBeam.setScale(2);
                    return guardianBeam;
                });

        AwakeningTarget awakeningTarget = new AwakeningTarget(targetPoint.getAdjustedLocation());
        awakeningTarget.addViewer(simulatorPlayer.getId());
        awakeningTarget.setDisplay(gameObject.getDisplay());

        var visualObjects = Stream.concat(Stream.of(awakeningTarget), beams).toList();
        visualObjectService.addVisualObjects(visualObjects);

        run(() -> {
            visualObjectService.removeVisualObjects(visualObjects);
        }, config.getFirstPhaseDuration());
        run(() -> {

        }, config.getFirstPhaseDuration().plus(config.getSecondPhaseDuration()));

        log.info("Player {} awakened object {}", simulatorPlayer.getId(), gameObject.getId());
    }

}
