package dev.matswuuu.simulator.donate.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RequestDonateProductPayload {

    @SerializedName("productId")
    private String productId;
    @SerializedName("count")
    private int count;

    @SerializedName("displayName")
    private String displayName;
    @SerializedName("price")
    private int price;
    @SerializedName("discount")
    private double discount;
    @SerializedName("playerBalance")
    private int playerBalance;
    @SerializedName("display")
    private Display display;
    @SerializedName("unavailableReason")
    private String unavailableReason;

    public RequestDonateProductPayload(String productId, int count) {
        this.productId = productId;
        this.count = count;
    }

}
