package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.simulator.reward.RewardMixin;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatMixin;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.exc.InvalidDefinitionException;

import static org.junit.jupiter.api.Assertions.*;

class RewardMixinTest {

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .addMixIn(Reward.class, RewardMixin.class)
            .addMixIn(Stat.class, StatMixin.class)
            .build();

    @Test
    void deserializes_statReward_fromItsTypeName() {
        Reward reward = MAPPER.readValue("""
                {
                  "type": "stat",
                  "id": "reward.damage",
                  "stat": { "type": "flat", "name": "damage", "displayName": "Damage", "value": 5.0 }
                }
                """, Reward.class);

        StatReward statReward = assertInstanceOf(StatReward.class, reward);
        assertEquals("reward.damage", statReward.getId());
        FlatStat stat = assertInstanceOf(FlatStat.class, statReward.getStat());
        assertEquals("damage", stat.getName());
        assertEquals(5.0, stat.getValue());
        assertFalse(statReward.isOneTime());
    }

    @Test
    void deserializes_gameObjectReward_fromItsTypeName() {
        Reward reward = MAPPER.readValue("""
                {
                  "type": "game-object",
                  "id": "reward.coin",
                  "name": "coin"
                }
                """, Reward.class);

        GameObjectReward gameObjectReward = assertInstanceOf(GameObjectReward.class, reward);
        assertEquals("coin", gameObjectReward.getName());
        assertTrue(gameObjectReward.isOneTime());
    }

    @Test
    void serializes_eachSubtypeUnderItsTypeName() {
        StatReward statReward = new StatReward();
        statReward.setId("reward.damage");
        FlatStat stat = new FlatStat();
        stat.setName("damage");
        statReward.setStat(stat);

        GameObjectReward gameObjectReward = new GameObjectReward();
        gameObjectReward.setId("reward.coin");
        gameObjectReward.setName("coin");

        assertTrue(MAPPER.writeValueAsString(statReward).contains("\"type\":\"" + StatReward.TYPE + "\""));
        assertTrue(MAPPER.writeValueAsString(gameObjectReward).contains("\"type\":\"" + GameObjectReward.TYPE + "\""));
    }

    @Test
    void mixinIsLoadBearing_becauseCommonsBaseClassCannotCarryJackson() {
        // Reward lives in commons, which has no Jackson dependency, so the polymorphic metadata has
        // to arrive from the mixin. Without it the abstract base has no type information at all.
        JsonMapper unmixed = JsonMapper.builder().addMixIn(Stat.class, StatMixin.class).build();

        InvalidDefinitionException failure = assertThrows(InvalidDefinitionException.class,
                () -> unmixed.readValue("{\"type\":\"stat\",\"stat\":{\"type\":\"flat\",\"name\":\"damage\"}}", Reward.class));
        assertTrue(failure.getMessage().contains("Reward"), failure.getMessage());
        assertTrue(failure.getMessage().contains("additional type information"), failure.getMessage());
    }

}
