package dev.matswuuu.simulator.lootbox;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.NavigableMap;
import java.util.Set;

@Data
public class LootBox {

    @SerializedName("id")
    private String id;
    @SerializedName("currency")
    private String currency;
    @SerializedName("keyCurrency")
    private String keyCurrency;
    @SerializedName("price")
    private NavigableMap<Integer, BigNumber> price;
    @SerializedName("rewards")
    private Set<LootBoxReward> rewards;
    @SerializedName("totalRewardsCount")
    private int totalRewardsCount;
    @SerializedName("settings")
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
        return price.multiply(1 - discount);
    }

}
