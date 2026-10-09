package dev.matswuuu.simulator.leaderboard.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class LeaderboardConfig {

    @NotEmpty
    private Set<@Valid LeaderboardDefinition> leaderboards;

}
