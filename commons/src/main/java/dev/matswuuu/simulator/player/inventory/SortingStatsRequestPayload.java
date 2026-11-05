package dev.matswuuu.simulator.player.inventory;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("playerId")
    private UUID playerId;
    @SerializedName("pageId")
    private String pageId;

}
