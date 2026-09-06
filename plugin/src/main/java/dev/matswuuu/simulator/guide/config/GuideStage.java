package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class GuideStage {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@Valid Requirement> requirements;

}
