package dev.matswuuu.simulator.requirement.config.world;

import dev.matswuuu.simulator.requirement.config.LocationRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class GoToPointRequirement extends Requirement implements LocationRequirement {

    @NotBlank
    private String pointName;
    private boolean showPathArrow;
    private boolean showMarker;
    private boolean showWaypointArrow;

    @Override
    public boolean isShowPathArrow() {
        return showPathArrow;
    }

    @Override
    public boolean isShowMarker() {
        return showMarker;
    }

    @Override
    public boolean isShowWaypointArrow() {
        return showWaypointArrow;
    }

}
