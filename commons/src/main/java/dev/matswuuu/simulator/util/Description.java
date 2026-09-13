package dev.matswuuu.simulator.util;

import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.Map;

@Builder
@Data
public class Description {

    private final String displayName;
    private final String info;
    @Builder.Default
    private final Map<String, String> text = Collections.emptyMap();

}
