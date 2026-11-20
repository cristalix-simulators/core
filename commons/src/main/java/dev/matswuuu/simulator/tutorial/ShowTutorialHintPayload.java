package dev.matswuuu.simulator.tutorial;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collection;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class ShowTutorialHintPayload {

    public static final String SHOW = "sim:tt-hint-sh";
    public static final String REMOVE = "sim:tt-hint-rm";

    @SerializedName("hints")
    private Collection<? extends HintData> hints;

}
