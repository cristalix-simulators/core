package dev.matswuuu.simulator.openstat.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class OpenStatConfig {

    @NotBlank
    private String modeKey;
    private String subModeKey;
    private List<@NotNull @Valid OpenStatStatisticDefinition> statistics = Collections.emptyList();

}
