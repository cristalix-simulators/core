package dev.matswuuu.simulator.visual.donate;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class DonateButtonData implements VisualObjectData {

    public static final String TYPE = "donate-button";

    private UUID id;
    private int price;
    private double discount;
    private double[] size;
    private double[] pos;
    private double[] rotation;
    private boolean purchased;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    public DonateButtonData copy() {
        DonateButtonData data = new DonateButtonData();
        data.setId(getId());
        data.setPrice(getPrice());
        data.setDiscount(getDiscount());
        data.setSize(getSize());
        data.setPos(getPos());
        data.setRotation(getRotation());
        data.setPurchased(isPurchased());
        return data;
    }

}
