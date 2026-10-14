package dev.matswuuu.simulator.settings;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatRecalculatedListener;
import dev.matswuuu.simulator.stat.Stats;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

import java.util.UUID;

@Slf4j
public class SpeedSettingsHandler implements
        UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings>,
        StatRecalculatedListener<SimulatorPlayer> {

    private static final String MODIFIER_NAME = "Custom Speed";
    private static final float MIN_WALK_SPEED = 0.2f;

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.getSpeedMultiplier() != currentSettings.getSpeedMultiplier();
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        Player player = simulatorPlayer.getPlayer();
        double multiplier = Math.clamp(settings.getSpeedMultiplier(), 0, 1);
        double speed = simulatorPlayer.getStatValue(Stats.SPEED).toDouble();

        AttributeModifier modifier = new AttributeModifier(
                UUID.randomUUID(),
                MODIFIER_NAME,
                speed * multiplier,
                AttributeModifier.Operation.ADD_NUMBER
        );

        AttributeInstance attribute = player.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        attribute.getModifiers().stream()
                .filter(m -> m.getName().equals(MODIFIER_NAME))
                .findFirst()
                .ifPresent(attribute::removeModifier);
        attribute.setBaseValue(MIN_WALK_SPEED);
        attribute.addModifier(modifier);
    }

    @Override
    public void onRecalculated(SimulatorPlayer statHolder, Stat stat, BigNumber newValue) {
        if (!Stats.SPEED.equals(stat.getName())) return;
        onUpdate(statHolder, statHolder.getSettings());
    }

}
