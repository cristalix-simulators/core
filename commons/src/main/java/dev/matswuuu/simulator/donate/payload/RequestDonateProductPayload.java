package dev.matswuuu.simulator.donate.payload;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RequestDonateProductPayload {

    private String productId;
    private int count;

    private String displayName;
    private int price;
    private double discount;
    private int playerBalance;
    private Display display;

    public RequestDonateProductPayload(String productId, int count) {
        this.productId = productId;
        this.count = count;
    }

}
