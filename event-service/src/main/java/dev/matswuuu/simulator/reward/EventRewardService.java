package dev.matswuuu.simulator.reward;

import com.mongodb.client.model.*;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.simulator.App;
import dev.matswuuu.simulator.event.RetrieveUngivenEventRewardPayload;
import dev.matswuuu.simulator.event.SaveEventRewardPayload;
import reactor.core.publisher.Mono;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EventRewardService {

    private final ISocketClient socketClient;
    private final MongoCollection<UngivenRewardData> rewardCollection;

    public EventRewardService(ISocketClient socketClient,
                              MongoDatabase database) {
        this.socketClient = socketClient;
        this.rewardCollection = database.getCollection("event_reward_" + App.PROFILE, UngivenRewardData.class);
        init();
    }

    private void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(SaveEventRewardPayload.class.getName())
                        .namespace(App.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(RetrieveUngivenEventRewardPayload.class.getName())
                        .namespace(App.NAMESPACE)
                        .notification(false)
                        .build()
        );

        socketClient.addListener(SaveEventRewardPayload.class, (_, payload) -> {
            saveReward(payload.getPoints()).subscribe();
        });
        // TODO: replace with retrieve
        socketClient.addListener(RetrieveUngivenEventRewardPayload.class, (realmId, payload) -> {
            UUID playerId = payload.getPlayerId();
            retrieveRewardData(playerId)
                    .defaultIfEmpty(new UngivenRewardData())
                    .subscribe(reward -> {
                        payload.setPoints(reward.getPoints());
                        socketClient.forward(realmId, payload);
                    });
        });
    }

    private Mono<Void> saveReward(Map<UUID, Integer> points) {
        if (points.isEmpty()) {
            return Mono.empty();
        }

        List<WriteModel<UngivenRewardData>> operations = new ArrayList<>();
        points.forEach((playerId, point) -> operations.add(
                new UpdateOneModel<>(
                        Filters.eq("_id", playerId),
                        Updates.inc("points", point),
                        new UpdateOptions().upsert(true)
                )
        ));
        return Mono.from(rewardCollection.bulkWrite(operations)).then();
    }

    private Mono<UngivenRewardData> retrieveRewardData(UUID playerId) {
        return Mono.from(
                rewardCollection.findOneAndUpdate(
                        Filters.eq("_id", playerId),
                        Updates.set("points", 0),
                        new FindOneAndUpdateOptions()
                                .returnDocument(ReturnDocument.AFTER)
                )
        );
    }

}
