package dev.matswuuu.simulator.world.config;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.world.config.worldentity.WorldEntityMetadataDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class SimulatorWorldDefinition extends AbstractWorldDefinition {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextureDisplay previewTexture;
    private Set<@Valid Requirement> requirements = Collections.emptySet();
    private Set<@Valid WorldEntityMetadataDefinition> entityMetadata = Collections.emptySet();
    private int teleportY;

    @SuppressWarnings("unchecked")
    public <T extends WorldEntityMetadataDefinition> Optional<T> getEntityMetadata(String id) {
        return entityMetadata.stream()
                .filter(definition -> definition.getId().equals(id))
                .findFirst()
                .map(definition -> (T) definition);
    }

}
