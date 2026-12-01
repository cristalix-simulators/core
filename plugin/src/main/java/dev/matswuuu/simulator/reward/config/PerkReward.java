package dev.matswuuu.simulator.reward.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Unlocks a perk for good, without a donate product behind it: a quest or a level reward, not
 * something the player can buy.
 *
 * <p>The unlock lives in the same persisted place as a purchased perk, so the perk is rebuilt on
 * every join exactly like a bought one. A {@link GameObjectReward} with the same name would only put
 * the perk object into the inventory, which does not unlock anything.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class PerkReward extends Reward {

    public static final String TYPE = "perk";

    /**
     * The name of a configured perk definition.
     */
    @NotBlank
    private String name;

    @Override
    public boolean isAncestorTo(Reward reward) {
        if (!(reward instanceof PerkReward perkReward)) return false;
        return perkReward.getName().equals(name);
    }

    /**
     * One-time: the unlock is persisted, so it must not be re-applied on join.
     */
    @Override
    public boolean isOneTime() {
        return true;
    }

}
