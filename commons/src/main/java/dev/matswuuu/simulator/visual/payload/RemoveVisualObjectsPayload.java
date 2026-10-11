package dev.matswuuu.simulator.visual.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RemoveVisualObjectsPayload {

    private Set<UUID> objectIds;

}
