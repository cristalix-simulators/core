package dev.matswuuu.simulator.game.payload;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UseItemPayload {

    public static final String CHANNEL = "sim:use-item";

    private String itemName;
    private BigNumber quantity;

}
