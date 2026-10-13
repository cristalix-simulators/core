package dev.matswuuu.simulator.reward;

import dev.matswuuu.simulator.base.BaseServiceApp;

import com.mongodb.client.model.*;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.mongodb.reactivestreams.client.MongoDatabase;
import dev.matswuuu.simulator.event.RetrieveUngivenEventRewardPayload;
import dev.matswuuu.simulator.event.RetrieveUngivenEventRewardPayload.EventPlacement;
import dev.matswuuu.simulator.event.SaveEventRewardPayload;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import ru.cristalix.core.network.Capability;
import ru.cristalix.core.network.ISocketClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
public class EventRewardService {

    private final ISocketClient socketClient;
    private final MongoCollection<UngivenRewardData> rewardCollection;

    public EventRewardService(ISocketClient socketClient,
                              MongoDatabase database) {
        this.socketClient = socketClient;
        this.rewardCollection = database.getCollection("event_reward_" + BaseServiceApp.PROFILE, UngivenRewardData.class);
        init();
    }

    private void init() {
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(SaveEventRewardPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(true)
                        .build()
        );
        socketClient.registerCapabilities(
                Capability.builder()
                        .className(RetrieveUngivenEventRewardPayload.class.getName())
                        .namespace(BaseServiceApp.NAMESPACE)
                        .notification(false)
                        .build()
        );

        socketClient.addListener(SaveEventRewardPayload.class, (_, payload) -> {
            saveRewards(payload.getEventId(), payload.getPlaces())
                    .subscribe(
                            _ -> log.info("Saved event rewards. eventId={}, players={}",
                                    payload.getEventId(), payload.getPlaces().size()),
                            ex -> log.error("Failed to save event rewards. eventId={}, players={}",
                                    payload.getEventId(), payload.getPlaces().size(), ex)
                    );
        });

        socketClient.addListener(RetrieveUngivenEventRewardPayload.class, (realmId, payload) -> {
            UUID playerId = payload.getPlayerId();
            takeRewards(playerId)
                    .subscribe(
                            rewards -> {
                                payload.setPlacements(toPlacements(rewards));
                                socketClient.forward(realmId, payload);
                            },
                            ex -> log.error("Failed to retrieve event rewards. playerId={}", playerId, ex)
                    );
        });
    }

    private static List<EventPlacement> toPlacements(UngivenRewardData rewardData) {
        return rewardData.getPlacements().stream()
                .filter(placement -> placement.getEventId() != null)
                .map(placement -> new EventPlacement(placement.getEventId(), placement.getPlace()))
                .toList();
    }

    private Mono<Void> saveRewards(String eventId, Map<UUID, Integer> places) {
        if (places.isEmpty()) {
            return Mono.empty();
        }

        List<WriteModel<UngivenRewardData>> operations = new ArrayList<>();
        places.forEach((playerId, place) -> operations.add(
                new UpdateOneModel<>(
                        Filters.eq("_id", playerId),
                        Updates.addToSet("placements", new RewardPlacement(eventId, place)),
                        new UpdateOptions().upsert(true)
                )
        ));
        return Mono.from(rewardCollection.bulkWrite(operations)).then();
    }

    private Mono<UngivenRewardData> takeRewards(UUID playerId) {
        return Mono.from(
                rewardCollection.findOneAndUpdate(
                        Filters.eq("_id", playerId),
                        Updates.set("placements", List.of()),
                        new FindOneAndUpdateOptions()
                                .returnDocument(ReturnDocument.BEFORE)
                )
        ).defaultIfEmpty(new UngivenRewardData());
    }

}