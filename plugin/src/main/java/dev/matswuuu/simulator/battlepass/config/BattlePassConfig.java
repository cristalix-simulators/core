package dev.matswuuu.simulator.battlepass.config;

import dev.matswuuu.config.wada.battlepass.BattlePassProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.ZoneId;
import java.util.List;

@Data
public class BattlePassConfig {

    @NotNull
    private ZoneId updateZone = ZoneId.of("Europe/Moscow");
    @Positive
    private int bundleLevels;
    @NotEmpty
    private List<@Valid BattlePassLevel> levels;
    @NotEmpty
    private List<@Valid BattlePassQuestCategory> questCategories;
    @Valid
    private BattlePassProperties menu;

}
