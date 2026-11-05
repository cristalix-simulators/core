package dev.matswuuu.simulator.visual.payload;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RemoveVisualObjectsPayload {

    @SerializedName("objectIds")
    private Set<UUID> objectIds;

}
