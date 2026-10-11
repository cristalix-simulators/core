package dev.matswuuu.simulator.reward;

import lombok.Data;
import org.bson.codecs.pojo.annotations.BsonId;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class UngivenRewardData {

    @BsonId
    private UUID playerId;
    private List<RewardPlacement> placements = new ArrayList<>();

}