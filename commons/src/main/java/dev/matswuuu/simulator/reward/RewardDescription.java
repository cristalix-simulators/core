package dev.matswuuu.simulator.reward;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Builder
@AllArgsConstructor
@Data
public class RewardDescription {

    private String displayName;
    private String description;
    private String currentValue;
    private String previousValue;
    @Builder.Default
    private List<String> lore = Collections.emptyList();

    public RewardDescription() {

    }

    public String getUpgradedValue() {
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
