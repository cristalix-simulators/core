package dev.matswuuu.simulator.donate.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GetDonatePurchaseStatePayload {

    public static final String REQUEST = "sim:req-don-pur-st";
    public static final String RESPONSE = "sim:res-don-pur-st";

    private String productId;
    private int totalBought;

    public GetDonatePurchaseStatePayload(String productId) {
        this.productId = productId;
    }

    public boolean isBought() {
        return totalBought > 0;
    }

}
