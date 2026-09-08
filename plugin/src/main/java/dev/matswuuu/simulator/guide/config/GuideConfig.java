package dev.matswuuu.simulator.guide.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class GuideConfig {

    @NotEmpty
    private List<@Valid GuideStage> stages;
    @NotEmpty
    private List<@Valid GuideCategory> categories;

}
