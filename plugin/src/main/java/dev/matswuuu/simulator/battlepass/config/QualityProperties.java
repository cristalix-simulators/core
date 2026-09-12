package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.config.wada.battlepass.TooltipProperties;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.common.economy.Quality;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QualityProperties {

    @NotBlank
    private String id;
    @NotBlank
    private String title;
    @NotNull
    private Color color;

    public Quality create() {
        return new Quality(id, title, color);
    }

}
