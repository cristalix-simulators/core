package dev.matswuuu.simulator.guide.requirement;

import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class InteractEntityRequirement extends Requirement implements LocationRequirement {

    @NotBlank
    private String key;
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
