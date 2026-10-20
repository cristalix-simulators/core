package dev.matswuuu.simulator.awakening;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.awakening.config.AwakeningConfig;
import dev.matswuuu.simulator.awakening.config.AwakeningMachine;
import dev.matswuuu.simulator.awakening.config.AwakeningProtectionCatalystDefinition;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.util.RarityUtils;
import dev.matswuuu.simulator.util.SoundUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.beam.GuardianBeam;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplay;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayDefinition;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.color.palette.Palette;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
public class AwakeningService {

    private final Cache<UUID, AwakeningSession> activeSessions = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();
    private final VisualObjectService visualObjectService;
    private final RequirementService requirementService;
    private final MenuService menuService;
    private final Plugin plugin;
    private final ConfigSupplier<AwakeningConfig> awakeningConfig;

    public AwakeningService(VisualObjectService visualObjectService,
                            RequirementService requirementService,
                            MenuService menuService,
                            Plugin plugin,
                            ConfigSupplier<AwakeningConfig> awakeningConfig) {
        this.visualObjectService = visualObjectService;
        this.requirementService = requirementService;
        this.menuService = menuService;
        this.plugin = plugin;
        this.awakeningConfig = awakeningConfig;
    }

    public Optional<AwakeningMachine> getMachine(String machineId) {
        return awakeningConfig.get().getMachines().stream()
                .filter(machine -> machine.getId().equals(machineId))
                .findFirst();
    }

    public Optional<String> getProtectionCatalystName() {
        return Optional.ofNullable(awakeningConfig.get().getProtectionCatalyst())
                .map(AwakeningProtectionCatalystDefinition::getName);
    }

    public double getAwakeningProbability(Awakened awakened, AwakeningMachine machine) {
        Rarity rarity = awakened instanceof HasRarity hasRarity
                ? hasRarity.getRarity() : Rarity.COMMON;
        double baseProbability = machine.getProbability(rarity);
        double reducedProbability = baseProbability
                - awakened.getAwakeningTimes() * machine.getSuccessProbabilityReductionPerLevel();
        return Math.max(reducedProbability, machine.getMinProbability());
    }

    public double getBaseStatUpgradePercent() {
        return awakeningConfig.get().getStatUpgradePercent();
    }

    private Set<GuardianBeam> getBeams(BaseWorld map,
                                       WorldPoint targetPoint,
                                       IdentifiableGameObject gameObject) {
        AwakeningConfig config = awakeningConfig.get();
        return map.getPoints(config.getBeamSourcePoint()).stream()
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

    }

    private BukkitTask run(Runnable action, Duration delay) {
        return Bukkit.getScheduler().runTaskLater(plugin, action, delay.toMillis() / 50);
    }

    private void cancelSession(SimulatorPlayer simulatorPlayer, AwakeningSession session) {
        session.tasks().forEach(BukkitTask::cancel);

        Set<VisualObject> objects = new HashSet<>(session.beams());
        objects.add(session.lazer());
        objects.add(session.target());
        visualObjectService.removeViewers(simulatorPlayer, objects);
    }

    private void sendResultNotification(SimulatorPlayer simulatorPlayer,
                                        boolean success,
                                        boolean protectedByCatalyst) {
        AwakeningConfig config = awakeningConfig.get();

        if (success) {
            NotificationService.success(simulatorPlayer,
                    SimulatorI18n.AWAKENING_RESULT_SUCCESS,
                    (int) (config.getStatUpgradePercent() * 100));
        } else if (protectedByCatalyst) {
            NotificationService.fail(simulatorPlayer, SimulatorI18n.AWAKENING_RESULT_FAILED_CATALYST);
        } else {
            NotificationService.fail(simulatorPlayer, SimulatorI18n.AWAKENING_RESULT_FAILED_BROKEN);
        }
    }

    public boolean rejectIfSessionActive(SimulatorPlayer simulatorPlayer) {
        AwakeningSession session = activeSessions.getIfPresent(simulatorPlayer.getId());
        if (session != null && session.isActive()) {
            menuService.showError(simulatorPlayer, SimulatorI18n.of(SimulatorI18n.AWAKENING_SESSION_ACTIVE));
            return true;
        }
        return false;
    }

    public boolean awake(SimulatorPlayer simulatorPlayer,
                         AwakeningMachine machine,
                         Awakened awakened,
                         AwakeningProtectionCatalyst catalyst) {
        if (rejectIfSessionActive(simulatorPlayer)) {
            return false;
        }
        AwakeningSession previous = activeSessions.getIfPresent(simulatorPlayer.getId());

        // Cancel a previous unfinished awakening so success/fail animations
        // from two attempts never play stacked at the same target point.
        if (previous != null) {
            cancelSession(simulatorPlayer, previous);
            activeSessions.invalidate(simulatorPlayer.getId());
        }

        IdentifiableGameObject gameObject = (IdentifiableGameObject) awakened;
        AwakeningConfig config = awakeningConfig.get();
        SimulatorWorld simulatorWorld = simulatorPlayer.getCurrentWorld();
        BaseWorld map = simulatorWorld.getMap();

        double probability = getAwakeningProbability(awakened, machine);
        boolean success = ThreadLocalRandom.current().nextDouble() < probability;

        if (success) {
            awakened.setAwakeningTimes(awakened.getAwakeningTimes() + 1);
        }

        WorldPoint targetPoint = map.requirePoint(config.getTargetObjectPoint());
        Set<GuardianBeam> beams = getBeams(map, targetPoint, gameObject);

        AwakeningTarget awakeningTarget = new AwakeningTarget(targetPoint.getAdjustedLocation());
        Display display = gameObject.getDisplay().copy();
        awakeningTarget.setDisplay(display);
        awakeningTarget.setScale(2.6);

        WorldDisplayDefinition lazerDefinition = config.getLazerDisplays().get(simulatorWorld.getId());
        WorldPoint worldPoint = map.requirePoint(lazerDefinition.getLocation());
        WorldDisplay lazerDisplay = new WorldDisplay(worldPoint.getAdjustedLocation());
        lazerDisplay.setModelDisplay(lazerDefinition.getDisplay());
        lazerDisplay.setScale(lazerDefinition.getScale());
        lazerDisplay.setSize(lazerDefinition.getSize());

        visualObjectService.addViewers(simulatorPlayer, Stream.concat(Stream.of(awakeningTarget), beams.stream()).toList());
        SoundUtils.play(simulatorPlayer.getPlayer(), config.getOnStartSound());

        Duration resultDuration = success ? config.getSuccessPhaseDuration() : config.getFailedPhaseDuration();
        Duration totalDuration = config.getFirstPhaseDuration();
        if (display instanceof ModelDisplay) {
            totalDuration = totalDuration.plus(config.getSecondPhaseDuration());
        }
        totalDuration = totalDuration.plus(resultDuration);
        long endTime = System.currentTimeMillis() + totalDuration.toMillis();

        List<BukkitTask> tasks = new ArrayList<>();
        AwakeningSession session = new AwakeningSession(awakeningTarget, beams, lazerDisplay, tasks, endTime);
        activeSessions.put(simulatorPlayer.getId(), session);

        Duration nextPhaseDuration = config.getFirstPhaseDuration();
        tasks.add(run(() -> {
            visualObjectService.removeViewers(simulatorPlayer, beams);
            visualObjectService.addViewers(simulatorPlayer, lazerDisplay);
        }, nextPhaseDuration));

        if (display instanceof ModelDisplay modelDisplay) {
            nextPhaseDuration = nextPhaseDuration.plus(config.getSecondPhaseDuration());
            tasks.add(run(() -> {
                visualObjectService.removeViewers(simulatorPlayer, lazerDisplay);
                modelDisplay.setAnimation(success ? config.getSuccessAnimation() : config.getFailedAnimation());
                visualObjectService.updateVisualObjects(awakeningTarget);
            }, nextPhaseDuration));
        }

        nextPhaseDuration = nextPhaseDuration.plus(resultDuration);
        tasks.add(run(() -> {
            sendResultNotification(simulatorPlayer, success, catalyst != null);
            visualObjectService.removeViewers(simulatorPlayer, awakeningTarget, lazerDisplay);
            activeSessions.asMap().remove(simulatorPlayer.getId(), session);

            SoundUtils.play(simulatorPlayer.getPlayer(),
                    success ? config.getOnSuccessSound() : config.getOnFailedSound());
        }, nextPhaseDuration));

        log.info("Player {} awakened object {}", simulatorPlayer.getId(), gameObject.getId());

        // Only a successful awakening counts; a broken or catalyst-saved item did not wake.
        if (success) {
            String objectType = simulatorPlayer.getInventory().getType(gameObject);
            requirementService.callListeners(
                    simulatorPlayer,
                    AwakeObjectRequirement.class,
                    new RequirementListener.Context(Map.of(
                            AwakeObjectRequirement.OBJECT_TYPE, objectType,
                            AwakeObjectRequirement.AWAKE_COUNT, new BigNumber(1)
                    ))
            );
        }

        simulatorPlayer.invalidateStatCache();

        return success;
    }

}
