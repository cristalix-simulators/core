package dev.matswuuu.simulator.event.booster.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class EffectBoosterRewardDefinition extends BoosterRewardDefinition {

    public static final String TYPE = "effect";

    @NotBlank
    private String effectType;
    private Duration duration;
    private int amplifier;
    private boolean ambient = true;
    private boolean particles = true;

    @Override
    public String getType() {
        return TYPE;
    }

    @JsonIgnore
    public PotionEffect toPotionEffect() {
        return new PotionEffect(
                PotionEffectType.getByName(effectType),
                (int) (duration.toMillis() / 50),
                amplifier,
                ambient,
                particles
        );
    }

}
