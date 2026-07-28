package dev.matswuuu.simulator.rebirth.upgrade;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.upgrade.RebirthUpgrade;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public interface RebirthUpgradeHandler<T extends RebirthUpgrade, P extends SimulatorPlayer> {

    default boolean supports(RebirthUpgrade upgrade) {
        Type superType = getClass().getGenericInterfaces()[0];
        if (superType instanceof ParameterizedType parameterized) {
            return parameterized.getActualTypeArguments()[0] == upgrade.getClass();
        }
        throw new IllegalStateException("Can not determine type of payload type");
    }

    String getDisplayName(T upgrade);

    String getDisplayValue(@Nullable T previousUpgrade, T upgrade);

}
