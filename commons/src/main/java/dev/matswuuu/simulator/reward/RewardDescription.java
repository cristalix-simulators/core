package dev.matswuuu.simulator.reward;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Builder
@AllArgsConstructor
@Data
public class RewardDescription {

    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("currentValue")
    private String currentValue;
    @SerializedName("previousValue")
    private String previousValue;
    @Builder.Default
    @SerializedName("lore")
    private List<String> lore = Collections.emptyList();

    public RewardDescription() {

    }

    /**
     * The value pair a stat reward upgrades through, or the single value there is when only one end
     * is set, or empty when a handler set neither.
     *
     * <p>Never the word "null". {@link String#format} writes a null argument out as those four
     * characters, and {@code mod}'s {@code RebirthMenuManager} passes the result straight to
     * {@code new Text(...)}, so a handler that leaves a value unset — as this class's own
     * {@link #RewardDescription()} and {@code GameObjectRewardHandler} both do — would otherwise put
     * it on screen in a menu.
     *
     * <p>Only the both-present form carries the {@code §a} colouring, since with both halves shown
     * the colour reads as belonging to the pair; a lone value is shown as the handler wrote it. The
     * single-value forms are not reached by any handler today — {@code StatRewardHandler} always
     * sets both and the rest set neither — and are here so that a handler that sets one cannot
     * render half an arrow.
     */
    public String getUpgradedValue() {
        if (currentValue == null) {
            return previousValue == null ? "" : previousValue;
        }
        if (previousValue == null) {
            return currentValue;
        }
        return String.format("§a%s §7\uE430 §a%s", previousValue, currentValue);
    }

    public List<String> getEffectiveLore() {
        if (lore.isEmpty() && previousValue != null && currentValue != null) {
            return Collections.singletonList(getUpgradedValue());
        } else {
            return lore;
        }
    }

}
