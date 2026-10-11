package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.NavigableMap;
import java.util.Set;

@Data
public class LootBox {

    private String id;
    private String currency;
    private NavigableMap<Integer, BigNumber> price;
    private Set<LootBoxReward> rewards;
    private int totalRewardsCount;
    private LootBoxSettings settings;

    public boolean isDonate() {
        return currency.equals("donate");
    }

    public String getDonateProductId() {
        if (!isDonate()) {
            throw new UnsupportedOperationException("Loot box is not paid with donate currency");
        }
        return String.format("loot-box-%s", id);
    }

    public BigNumber getLowestPrice() {
        return price.firstEntry().getValue();
    }

    public BigNumber getPrice(int count, double discount) {
        BigNumber price = this.price.get(count);
        return price.copy().multiply(1 - discount);
    }

}
