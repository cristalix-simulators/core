package dev.matswuuu.simulator.shop;

import lombok.Data;

import java.util.List;

@Data
public class ShopCategory {

    private String displayName;
    private List<ShopProduct> products;

}
