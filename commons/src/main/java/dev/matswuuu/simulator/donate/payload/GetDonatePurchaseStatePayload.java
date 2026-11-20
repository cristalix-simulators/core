package dev.matswuuu.simulator.donate.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GetDonatePurchaseStatePayload {

    public static final String REQUEST = "sim:req-don-pur-st";
    public static final String RESPONSE = "sim:res-don-pur-st";

    @SerializedName("productId")
    private String productId;
    @SerializedName("totalBought")
    private int totalBought;

    public GetDonatePurchaseStatePayload(String productId) {
        this.productId = productId;
    }

    public boolean isBought() {
        return totalBought > 0;
    }

}
