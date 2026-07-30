package dev.matswuuu.simulator.rebirth.requirement;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.requirement.RebirthRequirement;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

public interface RebirthRequirementHandler<T extends RebirthRequirement, P extends SimulatorPlayer> {

    default boolean supports(RebirthRequirement requirement) {
        Type superType = getClass().getGenericInterfaces()[0];
        if (superType instanceof ParameterizedType parameterized) {
            return parameterized.getActualTypeArguments()[0] == requirement.getClass();
        }
        throw new IllegalStateException("Can not determine type of payload type");
    }

    String getDisplayText(T requirement, P simulatorPlayer);

    default String getDetails(T requirement, P simulatorPlayer) {
        return null;
    }

    double getProgress(T requirement, P simulatorPlayer);

    default void onReborn(T requirement, P simulatorPlayer) {

    }

}
