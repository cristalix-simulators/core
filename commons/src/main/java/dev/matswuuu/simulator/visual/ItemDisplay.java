package dev.matswuuu.simulator.visual;

public interface ItemDisplay {

    // Generic because ItemStack are different on client and server
    <T> T getItem();

    default boolean isValid() {
        return getItem() != null;
    }

}
