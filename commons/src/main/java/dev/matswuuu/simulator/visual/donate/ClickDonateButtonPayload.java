package dev.matswuuu.simulator.visual.donate;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClickDonateButtonPayload {

    @SerializedName("buttonId")
    private UUID buttonId;

}
