package dev.matswuuu.simulator.player.inventory;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class SortingStatsRequestPayload {

    public static final String REQUEST_CHANNEL = "sim:sort-stats-req";
    public static final String RESPONSE_CHANNEL = "sim:sort-stats-res";

    private UUID playerId;
    private String pageId;

}
