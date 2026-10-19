package dev.matswuuu.simulator.guide.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@Data
public class GuideConfig {

    @NotEmpty
    private List<@Valid GuideStage> stages;
    @NotBlank
    private String startStage;
    private Set<String> hiddenObjectIds = Collections.emptySet();

}
