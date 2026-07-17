package dev.matswuuu.simulator.visual;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type",
        defaultImpl = BukkitItemDisplay.class
)
public interface ItemDisplayMixin {

}
