package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.Hint;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.util.GenericUtils;
import org.bukkit.World;

import java.util.Collection;

public interface HintTargetResolver<T extends Hint> {

    default boolean supports(Hint hint) {
        return GenericUtils.matchByGenericInterface(getClass(), hint);
    }

    Collection<? extends HintData> resolveTargets(World world, T hint);

}
