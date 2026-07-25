package dev.matswuuu.simulator.donate.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class BuyDonateProductPayload {

    private String productId;
    private int count;

    private String errorMessage;

    public BuyDonateProductPayload(String productId, int count) {
        this.productId = productId;
        this.count = count;
    }

}
