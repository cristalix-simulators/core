package dev.matswuuu.simulator.requirement;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Builder
@AllArgsConstructor
@Data
public class RequirementDescription {

    @SerializedName("displayName")
    private String displayName;

    public RequirementDescription() {

    }

}
