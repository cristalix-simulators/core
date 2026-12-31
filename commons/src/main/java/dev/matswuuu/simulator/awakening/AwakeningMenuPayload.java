package dev.matswuuu.simulator.awakening;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class AwakeningMenuPayload {

    public static final String OPEN_MENU = "sim:awaken-open";
    public static final String REQUEST_ITEMS = "sim:awak-req-items";
    public static final String RESPONSE_ITEMS = "sim:awak-resp-items";
    public static final String PURCHASE_REQUEST = "sim:awak-pur-req";
    public static final String PURCHASE_RESPONSE = "sim:awak-pur-res";

    // Open menu
    @SerializedName("machineId")
    private String machineId;
    @SerializedName("categories")
    private Map<String, String> categories;
    @SerializedName("balance")
    private Collection<GameResource> balance;
    @SerializedName("rezonitPrice")
    private int rezonitPrice;
    @SerializedName("catalyst")
    private AwakeningProtectionCatalyst catalyst;

    // Purchase request
    @SerializedName("useProtectionCatalyst")
    private boolean useProtectionCatalyst;

    // Items request
    @SerializedName("category")
    private String category;
    @SerializedName("offset")
    private int offset;

    // Items response
    @SerializedName("totalCount")
    private Map<String, Integer> totalCount;
    @SerializedName("items")
    private Map<String, List<IdentifiableGameObject>> items;
    /**
     * Awakening success probability (0..1) for each item in {@link #items}, keyed by item ID.
     */
    @SerializedName("probabilities")
    private Map<UUID, Double> probabilities;

    // Purchase request
    @SerializedName("itemId")
    private UUID itemId;

    // Purchase response
    @SerializedName("errorMessage")
    private String errorMessage;

}
