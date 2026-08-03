package dev.matswuuu.simulator.visual.display.model;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityModelDisplay extends ModelDisplay {

    public static final String TYPE = "entity";

    @NotBlank
    private String versionNbt = "bedrockModel2";

    @Override
    public EntityModelDisplay copy() {
        EntityModelDisplay display = new EntityModelDisplay();
        copyTo(display);
        display.setVersionNbt(getVersionNbt());
        return display;
    }

}
