package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.ElementHint;
import dev.matswuuu.simulator.tutorial.hint.ElementHintData;
import dev.matswuuu.simulator.tutorial.hint.HintData;

public class ElementHintTargetResolver implements HintTargetResolver<ElementHint> {

    @Override
    public HintData resolveTarget(ElementHint hint) {
        ElementHintData data = new ElementHintData();
        data.setElementId(hint.getElementId());
        return data;
    }

}
