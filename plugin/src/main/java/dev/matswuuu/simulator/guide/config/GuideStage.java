package dev.matswuuu.simulator.guide.config;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.Requirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class GuideStage {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotEmpty
    private List<@Valid Requirement> requirements;
    private Map<@NotBlank String, @Valid BigNumber> reward = new HashMap<>();

}
