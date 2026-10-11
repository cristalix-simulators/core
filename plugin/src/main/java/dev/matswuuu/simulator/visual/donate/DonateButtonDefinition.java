package dev.matswuuu.simulator.visual.donate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DonateButtonDefinition {

    private String key;
    @Min(1)
    private int price;
    @Size(min = 2, max = 2)
    private double[] size;
    @NotBlank
    private String location;
    @NotBlank
    private String donateItemKey;

}
