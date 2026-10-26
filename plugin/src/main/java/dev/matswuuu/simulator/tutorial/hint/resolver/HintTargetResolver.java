package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.Hint;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.util.GenericUtils;

public interface HintTargetResolver<T extends Hint> {

    default boolean supports(Hint hint) {
        return GenericUtils.matchByGenericInterface(getClass(), hint);
    }

    HintData resolveTarget(T hint);

}
