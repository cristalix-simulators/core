package dev.matswuuu.simulator.requirement;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Builder
@AllArgsConstructor
@Data
public class RequirementDescription {

    private String displayName;

    public RequirementDescription() {

    }

}
