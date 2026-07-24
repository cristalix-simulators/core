package dev.matswuuu.simulator.visual.model;

import dev.matswuuu.simulator.visual.ModelDisplay;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityModelDisplay extends ModelDisplay {

    public static final String TYPE = "entity";

    @NotBlank
    private String versionNbt = "bedrockModel2";

}
