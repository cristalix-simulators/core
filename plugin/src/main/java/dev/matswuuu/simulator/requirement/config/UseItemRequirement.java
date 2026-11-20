package dev.matswuuu.simulator.requirement.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Use a number of items, optionally of one kind.
 *
 * <p>{@link dev.matswuuu.simulator.game.UseItemHandler} reports every use with the quantity that
 * was actually used, so a use that the handler refuses does not count.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class UseItemRequirement extends Requirement {

    public static final String QUANTITY = "useItemQuantity";
    public static final String ITEM_NAME = "useItemName";

    /**
     * The name of the item that counts. Null means any item.
     */
    private String itemName;
    @Valid
    private BigNumber quantity = new BigNumber(1);

    public boolean matches(String itemName) {
        return this.itemName == null || this.itemName.equals(itemName);
    }

}
