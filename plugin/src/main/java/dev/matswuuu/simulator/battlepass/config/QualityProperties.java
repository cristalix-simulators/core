package dev.matswuuu.simulator.battlepass.config;

import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.common.economy.Quality;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QualityProperties {

    @NotBlank
    private String id;
    private String title;
    private Color color;

    public Quality create() {
        Quality existing = Quality.getById(id);
        return existing == null ? new Quality(id, title, color) : existing;
    }

}
