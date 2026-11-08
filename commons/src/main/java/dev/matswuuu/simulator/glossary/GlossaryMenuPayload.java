package dev.matswuuu.simulator.glossary;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("category")
    private String category;
    @SerializedName("offset")
    private int offset;

    @SerializedName("total")
    private int total;
    @SerializedName("objects")
    private List<ObjectData> objects;
    @SerializedName("categories")
    private Map<String, String> categories;
    /** Name of the object to preselect in {@link #category} when the menu opens; {@code null} selects the first available one. */
    @SerializedName("selectedObject")
    private String selectedObject;

    @Data
    public static class ObjectData {

        @SerializedName("name")
        private String name;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("display")
        private Display display;
        @SerializedName("rarity")
        private Rarity rarity;
        @SerializedName("stats")
        private StatRangeSet stats;
        @SerializedName("location")
        private String location;
        @SerializedName("available")
        private boolean available;

    }

}