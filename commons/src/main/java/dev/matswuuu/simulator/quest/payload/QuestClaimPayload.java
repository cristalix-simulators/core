package dev.matswuuu.simulator.quest.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class QuestClaimPayload {

    public static final String REQUEST = "sim:quest-claim";

    private String branchId;
    private String questId;

}
