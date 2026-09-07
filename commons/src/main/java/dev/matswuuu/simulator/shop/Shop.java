package dev.matswuuu.simulator.shop;

import lombok.Data;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Data
public class Shop {

    private String id;
    private String displayName;
    private Set<String> paymentResources;
    private List<ShopCategory> categories;

    public Optional<ShopProduct> getProduct(String productName) {
        return categories.stream()
                .flatMap(category -> category.getProducts().stream())
                .filter(product -> product.getGameObject().getName().equals(productName))
                .findFirst();
    }

}
