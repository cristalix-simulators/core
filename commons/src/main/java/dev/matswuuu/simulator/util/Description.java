package dev.matswuuu.simulator.util;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Builder
@AllArgsConstructor
@Data
@Deprecated
public class Description {

    private String displayName;
    private String info;
    @Builder.Default
    private List<String> lore = Collections.emptyList();
    @Builder.Default
    private Map<String, String> text = Collections.emptyMap();

    public Description() {

    }

}
