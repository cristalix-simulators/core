package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ElementHintData extends HintData {

    public static final String TYPE = "element";

    private String sequenceId;
    private String startHintKey;
    private String showHintKey;

}
