package dev.matswuuu.simulator.awakening;

import com.google.common.collect.Sets;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.RarityUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.beam.GuardianBeam;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplay;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayDefinition;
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

    public Optional<AwakeningMachine> getMachine(String machineId) {
        return awakeningConfig.get().getMachines().stream()
                .filter(machine -> machine.getId().equals(machineId))
                .findFirst();
    }

    private void run(Runnable action, Duration delay) {
        Bukkit.getScheduler().runTaskLater(plugin, action, delay.toMillis() / 50);
    }

    public void awake(SimulatorPlayer simulatorPlayer, IdentifiableGameObject gameObject) {
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
        BaseWorld map = simulatorWorld.getMap();

        AwakeningConfig config = awakeningConfig.get();
        WorldPoint targetPoint = map.requirePoint(config.getTargetObjectPoint());
        Set<GuardianBeam> beams = map.getPoints(config.getBeamSourcePoint()).stream()
                .map(point -> {
                    Color color = gameObject instanceof HasRarity hasRarity
                            ? RarityUtils.getColor(hasRarity.getRarity()) : config.getDefaultBeamColor();

                    GuardianBeam guardianBeam = new GuardianBeam(point.getAdjustedLocation());
                    guardianBeam.setColorOverrides(Map.of(
                            0, Palette.WHITE,
                            (int) config.getFirstPhaseDuration().dividedBy(2).toMillis(), color
                    ));
                    guardianBeam.setEndPos(targetPoint.getAdjustedLocation());
                    guardianBeam.setScale(2);
                    return guardianBeam;
                })
                .collect(Collectors.toSet());

        AwakeningTarget awakeningTarget = new AwakeningTarget(targetPoint.getAdjustedLocation());
        awakeningTarget.setDisplay(gameObject.getDisplay());
        awakeningTarget.setScale(3);

        visualObjectService.addViewers(simulatorPlayer, Stream.concat(Stream.of(awakeningTarget), beams.stream()).toList());

        WorldDisplayDefinition lazerDefinition = config.getLazerDisplay();
        WorldPoint worldPoint = map.requirePoint(lazerDefinition.getLocation());
        WorldDisplay worldDisplay = new WorldDisplay(worldPoint.getAdjustedLocation());
        worldDisplay.setModelDisplay(lazerDefinition.getDisplay());
        worldDisplay.setScale(lazerDefinition.getScale());
        worldDisplay.setSize(lazerDefinition.getSize());

        run(() -> {
            visualObjectService.removeViewers(simulatorPlayer, beams);
            visualObjectService.addViewers(simulatorPlayer, worldDisplay);
        }, config.getFirstPhaseDuration());
        run(() -> {
            visualObjectService.removeViewers(simulatorPlayer, awakeningTarget, worldDisplay);
        }, config.getFirstPhaseDuration().plus(config.getSecondPhaseDuration()));

        log.info("Player {} awakened object {}", simulatorPlayer.getId(), gameObject.getId());
    }

}
