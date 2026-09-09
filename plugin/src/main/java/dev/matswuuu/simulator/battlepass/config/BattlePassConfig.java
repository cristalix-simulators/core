package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.config.wada.battlepass.BattlePassProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.time.ZoneId;
import java.util.List;

@Data
public class BattlePassConfig {

    @NotBlank
    private ZoneId updateZone = ZoneId.of("Europe/Moscow");
    @NotEmpty
    private List<@Valid BattlePassLevel> levels;
    @NotEmpty
    private List<@Valid BattlePassQuestCategory> questCategories;
    @Valid
    private BattlePassProperties menu;

}
