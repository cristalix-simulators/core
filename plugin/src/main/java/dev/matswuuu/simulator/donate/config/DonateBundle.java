package dev.matswuuu.simulator.donate.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Map;

@Data
public class DonateBundle {

    @NotBlank
    private String id;
    @NotEmpty
    private Map<@NotBlank String, @Positive Integer> products;

}
