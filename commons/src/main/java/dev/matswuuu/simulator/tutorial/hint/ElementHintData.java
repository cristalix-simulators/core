package dev.matswuuu.simulator.tutorial.hint;

import com.google.gson.annotations.SerializedName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ElementHintData extends HintData {

    public static final String TYPE = "element";

    @SerializedName("sequenceId")
    private String sequenceId;
    @SerializedName("startHintKey")
    private String startHintKey;
    @SerializedName("showHintKey")
    private String showHintKey;

}
