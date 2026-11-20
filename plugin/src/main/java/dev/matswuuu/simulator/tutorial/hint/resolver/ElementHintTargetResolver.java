package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.ElementHint;
import dev.matswuuu.simulator.tutorial.hint.ElementHintData;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import org.bukkit.World;

import java.util.Collection;
import java.util.Set;

public class ElementHintTargetResolver implements HintTargetResolver<ElementHint> {

    @Override
    public Collection<? extends HintData> resolveTargets(World world, ElementHint hint) {
        ElementHintData data = new ElementHintData();
        data.setSequenceId(hint.getSequenceId());
        data.setStartHintKey(hint.getStartHintKey());
        data.setShowHintKey(hint.getShowHintKey());
        return Set.of(data);
    }

}
