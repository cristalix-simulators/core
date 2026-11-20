package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.stat.range.StatRange;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class SortingStatsResponsePayload {

    @SerializedName("stats")
    private List<StatRange<?>> stats;

}
