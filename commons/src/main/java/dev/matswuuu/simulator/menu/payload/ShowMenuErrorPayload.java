package dev.matswuuu.simulator.menu.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ShowMenuErrorPayload {

    private String reason;
    private String errorMessage;

}
