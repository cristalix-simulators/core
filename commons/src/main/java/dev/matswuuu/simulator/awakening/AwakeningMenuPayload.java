package dev.matswuuu.simulator.awakening;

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
    private String machineId;
    private Map<String, String> categories;
    private Collection<GameResource> balance;
    private int rezonitPrice;
    private AwakeningProtectionCatalyst catalyst;

    // Purchase request
    private boolean useProtectionCatalyst;

    // Items request
    private String category;
    private int offset;

    // Items response
    private Map<String, Integer> totalCount;
    private Map<String, List<IdentifiableGameObject>> items;

    // Purchase request
    private UUID itemId;

    // Purchase response
    private String errorMessage;

}
