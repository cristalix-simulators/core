package dev.matswuuu.simulator.visual.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class UpdateVisualObjectsPayload {

    @SerializedName("objects")
    private Set<VisualObjectData> objects;

}
