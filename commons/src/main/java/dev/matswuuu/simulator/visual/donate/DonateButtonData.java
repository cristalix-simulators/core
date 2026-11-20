package dev.matswuuu.simulator.visual.donate;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class DonateButtonData implements VisualObjectData {

    public static final String TYPE = "donate-button";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("price")
    private int price;
    @SerializedName("discount")
    private double discount;
    @SerializedName("size")
    private double[] size;
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation;
    @SerializedName("purchased")
    private boolean purchased;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return key;
    }

    public DonateButtonData copy() {
        DonateButtonData data = new DonateButtonData();
        data.setId(getId());
        data.setKey(getKey());
        data.setPrice(getPrice());
        data.setDiscount(getDiscount());
        data.setSize(getSize());
        data.setPos(getPos());
        data.setRotation(getRotation());
        data.setPurchased(isPurchased());
        return data;
    }

}
