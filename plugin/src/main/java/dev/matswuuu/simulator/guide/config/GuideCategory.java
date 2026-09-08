package dev.matswuuu.simulator.guide.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class GuideCategory {

    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@NotBlank String> stages;

}
