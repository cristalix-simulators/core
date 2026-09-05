package dev.matswuuu.simulator.glossary;

import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.stat.range.StatRangeSet;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor
@Data
public class GlossaryMenuPayload {

    public static final String REQUEST_GLOSSARY_MENU = "sim:req-glossary";
    public static final String RESPONSE_GLOSSARY_MENU = "sim:res-glossary";
    public static final String OPEN_GLOSSARY_MENU = "sim:op-glossary";

    private String category;
    private int offset;

    private int total;
    private List<ObjectData> objects;
    private Map<String, String> categories;

    @Data
    public static class ObjectData {

        private String name;
        private String displayName;
        private Display display;
        private Rarity rarity;
        private StatRangeSet stats;
        private String location;
        private boolean available;

    }

}