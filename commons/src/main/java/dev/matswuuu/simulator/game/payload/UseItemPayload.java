package dev.matswuuu.simulator.game.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UseItemPayload {

    public static final String CHANNEL = "sim:use-item";
    public static final String RESPONSE_CHANNEL = "sim:use-item-r";

    @SerializedName("itemName")
    private String itemName;
    @SerializedName("quantity")
    private BigNumber quantity;

}
