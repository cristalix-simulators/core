package dev.matswuuu.simulator.util;

import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class Description {

    private final String displayName;
    private final String info;

}
