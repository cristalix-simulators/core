package dev.matswuuu.simulator.player.inventory;

import dev.matswuuu.simulator.stat.range.StatRange;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class SortingStatsResponsePayload {

    private List<StatRange<?>> stats;

}
