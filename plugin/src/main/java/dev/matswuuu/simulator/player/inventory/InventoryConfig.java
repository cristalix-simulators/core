package dev.matswuuu.simulator.player.inventory;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class InventoryConfig {

    private Set<@NotBlank String> hiddenObjects = Collections.emptySet();

}
