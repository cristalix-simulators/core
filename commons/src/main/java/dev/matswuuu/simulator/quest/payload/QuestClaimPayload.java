package dev.matswuuu.simulator.quest.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class QuestClaimPayload {

    public static final String REQUEST = "sim:quest-claim";

    @SerializedName("branchId")
    private String branchId;
    @SerializedName("questId")
    private String questId;

}
