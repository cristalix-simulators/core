package dev.matswuuu.simulator.reward.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Grants a donate product for free, as if the player had bought it.
 *
 * <p>Use it for products whose ownership is read from {@code purchasedDonate}, such as perks or
 * loot box options like {@code loot-box-x3-open}. A {@link GameObjectReward} with the same name only
 * puts the perk object into the inventory, which does not unlock anything.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class DonateReward extends Reward {

    public static final String TYPE = "donate";

    /**
     * The donate product id, as matched by the registered donate processors.
     */
    @NotBlank
    private String productId;
    @Min(1)
    private int count = 1;

    @Override
    public boolean isAncestorTo(Reward reward) {
        if (!(reward instanceof DonateReward donateReward)) return false;
        return donateReward.getProductId().equals(productId);
    }

    /**
     * One-time: the grant is stored in {@code purchasedDonate}, which is persisted and read again on
     * join, so it must not be re-applied.
     */
    @Override
    public boolean isOneTime() {
        return true;
    }

}
