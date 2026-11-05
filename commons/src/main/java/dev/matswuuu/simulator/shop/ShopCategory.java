package dev.matswuuu.simulator.shop;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.List;

@Data
public class ShopCategory {

    @SerializedName("displayName")
    private String displayName;
    @SerializedName("products")
    private List<ShopProduct> products;

}
