package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ElementHint extends Hint {

    public static final String TYPE = ElementHintData.TYPE;

    private String sequenceId;
    private String startHintKey;
    private String showHintKey;

}
