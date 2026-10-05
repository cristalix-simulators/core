package dev.matswuuu.simulator.reward;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins that {@link RewardDescription} never renders the word "null" into a menu.
 *
 * <p>Both consumers of this DTO build UI straight from its strings: {@code mod}'s
 * {@code RebirthMenuManager} hands {@code getUpgradedValue()} to {@code new Text(...)}, and
 * {@code QuestInfoModal} hands {@code getEffectiveLore()} to a Wada tooltip. {@code String.format}
 * and {@code String.join} both turn a null element into those four characters, so a handler that
 * leaves a field unset — as {@code RewardHandler}'s all-empty default does, and as
 * {@code GameObjectRewardHandler} does for both values — would show a player the literal text
 * "null" instead of an absent value.
 */
class RewardDescriptionTest {

    /**
     * A stat reward carries both ends of the upgrade arrow, so this is the shape the rebirth menu
     * renders: previous value, separator, next value.
     */
    @Test
    void upgradedValueShowsBothEndsOfTheUpgrade() {
        RewardDescription description = description("0", "+10%");

        assertEquals("§a0 §7\uE430 §a+10%", description.getUpgradedValue());
    }

    /**
     * The reported symptom on a menu: no previous or current value at all. Empty is the only honest
     * rendering — there is no upgrade to show.
     */
    @Test
    void upgradedValueIsEmptyWhenThereIsNeitherValue() {
        assertEquals("", description(null, null).getUpgradedValue());
    }

    /**
     * One end present, the other not. The arrow needs both, so the one value is shown on its own
     * rather than with a missing half.
     */
    @Test
    void upgradedValueShowsTheSingleValueItHas() {
        assertEquals("+10%", description(null, "+10%").getUpgradedValue());
        assertEquals("0", description("0", null).getUpgradedValue());
    }

    /**
     * Explicit lore wins over the value pair, and the guard that decides it must keep working: it
     * is what keeps a handler that sets neither from rendering an empty tooltip line.
     */
    @Test
    void effectiveLorePrefersExplicitLore() {
        RewardDescription withLore = RewardDescription.builder()
                .previousValue("0")
                .currentValue("+10%")
                .lore(Arrays.asList("первая строка", "вторая строка"))
                .build();
        assertEquals(Arrays.asList("первая строка", "вторая строка"), withLore.getEffectiveLore());

        RewardDescription withoutLore = RewardDescription.builder()
                .previousValue("0")
                .currentValue("+10%")
                .build();
        assertEquals(Collections.singletonList(withoutLore.getUpgradedValue()), withoutLore.getEffectiveLore());

        RewardDescription noValues = RewardDescription.builder().build();
        assertTrue(noValues.getEffectiveLore().isEmpty(),
                "a description with no values and no lore yields no lore lines");
    }

    private static RewardDescription description(String previousValue, String currentValue) {
        return RewardDescription.builder()
                .previousValue(previousValue)
                .currentValue(currentValue)
                .build();
    }

}