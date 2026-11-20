package dev.matswuuu.simulator.shop;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Data
public class Shop {

    @SerializedName("id")
    private String id;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("paymentResources")
    private Set<String> paymentResources;
    @SerializedName("categories")
    private List<ShopCategory> categories;

    public Optional<ShopProduct> getProduct(String productName) {
        return categories.stream()
                .flatMap(category -> category.getProducts().stream())
                .filter(product -> product.getGameObject().getName().equals(productName))
                .findFirst();
    }

}
