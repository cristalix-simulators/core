package dev.matswuuu.simulator.visual.display.item;

import dev.xdark.clientapi.item.ItemStack;
import lombok.Data;

@Data
public class ClientItemDisplay implements ItemDisplay {

    private ItemStack item;

    @SuppressWarnings("unchecked")
    @Override
    public <T> T getItem() {
        return (T) item;
    }

    @Override
    public ClientItemDisplay copy() {
        ClientItemDisplay display = new ClientItemDisplay();
        display.setItem(item);
        return display;
    }

}
