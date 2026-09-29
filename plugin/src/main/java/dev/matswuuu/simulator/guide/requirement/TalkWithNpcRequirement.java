package dev.matswuuu.simulator.guide.requirement;

import dev.matswuuu.config.wada.dialog.DialogProperties;
import dev.matswuuu.config.wada.vanilladialog.VanillaDialogProperties;
import dev.matswuuu.simulator.requirement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class TalkWithNpcRequirement extends Requirement implements LocationRequirement {

    @NotBlank
    private String npcKey;
    @Valid
    private DialogProperties dialog;
    @Valid
    private VanillaDialogProperties vanillaDialog;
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
