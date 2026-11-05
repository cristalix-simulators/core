package dev.matswuuu.simulator.donate.payload;

import com.google.gson.annotations.SerializedName;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class BuyDonateProductPayload {

    @SerializedName("productId")
    private String productId;
    @SerializedName("count")
    private int count;

    @SerializedName("errorMessage")
    private String errorMessage;

    public BuyDonateProductPayload(String productId, int count) {
        this.productId = productId;
        this.count = count;
    }

}
