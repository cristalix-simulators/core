package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.simulator.battlepass.persistent.PlayerBattlePassStoreDocument;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerBattlePassStoreTest {

    private static Reward reward(String id) {
        // Reward is abstract, so a test needs a concrete type. StatReward wants a Stat for
        // isAncestorTo, which nothing here calls, so it is constructed bare.
        StatReward reward = new StatReward();
        reward.setId(id);
        return reward;
    }

    @Test
    void addClaimedReward_marksTheRewardClaimed() {
        PlayerBattlePassStore store = new PlayerBattlePassStore();

        store.addClaimedReward("coins");

        assertTrue(store.isClaimed("coins"), "a recorded reward must read as claimed");
    }

    /**
     * The claim listeners mark before they grant, so the second click on a tier that has already paid
     * out reaches this call rather than being turned away by a guard. The guard is what has to hold:
     * this throw is a handler blowing up, not a result the client can be shown.
     */
    @Test
    void addClaimedReward_aSecondTime_throws() {
        PlayerBattlePassStore store = new PlayerBattlePassStore();
        store.addClaimedReward("coins");

        assertThrows(IllegalStateException.class, () -> store.addClaimedReward("coins"),
                "recording the same reward twice must not be silently accepted");
    }

    /**
     * A RANDOM tier is one pick, and {@code isAnyClaimed} is the whole of that rule: once any reward in
     * the tier is recorded the tier reads as taken, which is what stops the siblings being paid out on a
     * later claim. Were this an "all" instead, a rolled reward would leave its tier claimable again.
     */
    @Test
    void isAnyClaimed_isFalseUntilOneOfTheRewardsIsClaimed() {
        PlayerBattlePassStore store = new PlayerBattlePassStore();
        List<Reward> tier = List.of(reward("sword"), reward("shield"));

        assertFalse(store.isAnyClaimed(tier), "an untouched tier must read as unclaimed");

        store.addClaimedReward("sword");

        assertTrue(store.isAnyClaimed(tier), "one recorded reward must take the whole tier with it");
    }

    @Test
    void roundTrip_preservesClaimedRewardIds() {
        PlayerBattlePassStore store = new PlayerBattlePassStore();
        store.addClaimedReward("sword");
        store.addClaimedReward("shield");

        PlayerBattlePassStore restored = PlayerBattlePassStoreDocument.to(PlayerBattlePassStoreDocument.from(store));

        assertTrue(restored.isClaimed("sword"), "a recorded reward must survive the round trip");
        assertTrue(restored.isClaimed("shield"), "a second recorded reward must survive independently");
    }

    /**
     * Both directions copy the set, and the claim listeners keep writing to the live store after a
     * snapshot may already have been handed to the persistence layer. An alias would let a claim rewrite
     * a document that was meant to describe the state before it.
     */
    @Test
    void roundTrip_doesNotAliasTheClaimedSet() {
        PlayerBattlePassStore store = new PlayerBattlePassStore();
        store.addClaimedReward("sword");

        PlayerBattlePassStoreDocument document = PlayerBattlePassStoreDocument.from(store);
        PlayerBattlePassStore restored = PlayerBattlePassStoreDocument.to(document);

        assertNotSame(store.getClaimedRewards(), document.getClaimedRewards(),
                "the written document must not be the live store's own set");
        assertNotSame(document.getClaimedRewards(), restored.getClaimedRewards(),
                "the loaded store must not be the document's own set");

        store.addClaimedReward("shield");
        assertFalse(restored.isClaimed("shield"),
                "a claim recorded after the snapshot must not reach the loaded copy");
    }

    @Test
    void from_anEmptyStore_writesAnEmptySet() {
        PlayerBattlePassStoreDocument document = PlayerBattlePassStoreDocument.from(new PlayerBattlePassStore());

        assertNotNull(document.getClaimedRewards(), "an empty store must still write a set");
        assertTrue(document.getClaimedRewards().isEmpty(), "an empty store must write no claimed rewards");
    }
}
