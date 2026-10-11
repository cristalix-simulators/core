package dev.matswuuu.simulator.leaderboard.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
public class LeaderboardDefinition {

    private Set<UUID> hiddenPlayers = Collections.emptySet();
    /**
     * The board's cells, in board order. {@code columns.get(0)} fills the board's first cell of every
     * row.
     *
     * <p>Config migration: {@code criterion}, {@code statisticPeriod} and {@code format} moved from
     * this object down to {@link LeaderboardColumnDefinition}, which owns them per column, because a
     * board may now mix providers freely - a statistics column next to a display name column, or two
     * statistics columns reading different criteria. The board's statistic period is no longer a
     * field of its own either: it is the ranking column's {@code period}, and every other
     * statistics-backed column must declare the same one. Existing configs must nest those three keys
     * under the column that uses them.
     *
     * <p>{@code @NotEmpty} is what makes that migration mistake loud. Jackson ignores the three
     * removed keys rather than rejecting them, so an un-migrated board deserialises with the empty
     * list this field defaults to and would otherwise pass config load and fail at first use, long
     * after the config was written - which, because the build is lazy and runs on the scheduler
     * thread, is where a bad board used to go unnoticed.
     */
    @NotEmpty
    private List<@Valid LeaderboardColumnDefinition> columns = new ArrayList<>();
    @Min(1)
    private int entriesLimit;
    @NotNull
    private Duration updateInterval;
    @NotEmpty
    private Set<@NotBlank String> boardKeys;
    private boolean showSelfContent = true;

}
