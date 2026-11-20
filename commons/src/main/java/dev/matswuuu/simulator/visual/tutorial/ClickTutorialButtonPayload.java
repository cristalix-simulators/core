package dev.matswuuu.simulator.visual.tutorial;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClickTutorialButtonPayload {

    @SerializedName("buttonId")
    private UUID buttonId;

}
