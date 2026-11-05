package dev.matswuuu.simulator.menu.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class ShowMenuErrorPayload {

    @SerializedName("errorMessage")
    private String errorMessage;

}
