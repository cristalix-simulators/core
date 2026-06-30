package dev.matswuuu.simulator.lootbox;

import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.manager.TextureManager;
import gg.cristalix.enginex.util.NumberFormatter;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Accessors(chain = true)
@Data
public class LootBoxSettings {

    private boolean enableDropHide;
    private boolean enableBan;
    private boolean realisticProbability;
    private boolean donateModal = true;

    private String title = "Лутбокс";
    private Set<RollSpeed> rollSpeeds;
    private Set<Integer> amounts;
    private String unavailableMessage = "Приобретите в донат-магазине";

    private String currencyEmoji;
    private Function<Double, String> priceFormatter = NumberFormatter::formatLargeNumber;

    private Color backgroundColor = Palette.GRAY_DARK_62;
    private Color secondaryColor = Palette.GRAY_62;
    private ButtonColor buttonColor = ButtonColor.GRAY_62;
    private Function<LootBoxReward, Color> rarityColorProvider;

    @SuppressWarnings("unchecked")
    public <T extends LootBoxReward> LootBoxSettings setRarityColorProvider(Function<T, Color> rarityColorProvider) {
        this.rarityColorProvider = (Function<LootBoxReward, Color>) rarityColorProvider;
        return this;
    }

    public List<RollSpeed> getRollSpeeds() {
        return rollSpeeds.stream()
                .sorted()
                .collect(Collectors.toList());
    }

    public List<Integer> getAmounts() {
        return amounts.stream()
                .sorted()
                .collect(Collectors.toList());
    }

}
