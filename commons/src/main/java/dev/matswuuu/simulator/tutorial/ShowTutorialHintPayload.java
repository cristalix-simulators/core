package dev.matswuuu.simulator.tutorial;

import dev.matswuuu.simulator.tutorial.hint.HintData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class ShowTutorialHintPayload {

    public static final String SHOW = "sim:tt-hint-sh";
    public static final String REMOVE = "sim:tt-hint-rm";

    private HintData hintData;

}
