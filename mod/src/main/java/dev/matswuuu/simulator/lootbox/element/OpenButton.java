package dev.matswuuu.simulator.lootbox.element;

import dev.matswuuu.simulator.lootbox.LootBox;
import dev.matswuuu.simulator.lootbox.LootBoxMenu;
import dev.matswuuu.simulator.lootbox.LootBoxSettings;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxData;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.util.TextUtil;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class OpenButton extends Button {

    private final LootBoxMenu menu;

    public OpenButton(LootBoxMenu menu) {
        this.menu = menu;

        registerEvent(ButtonLeftActionEvent.class, event -> {
            setActiveInstant(false);
            menu.unbox();
        });
    }

    public void updateText() {
        int selectedCount = menu.getSelectedCount();
        if (selectedCount < 1) return;

        LootBox lootBox = menu.getLootBox();
        LootBoxSettings settings = lootBox.getSettings();
        PlayerLootBoxData playerData = menu.getPlayerData();
        String emoji = settings.getCurrencyEmoji();
        double discount = playerData.getDiscount();

        BigNumber price = lootBox.getPrice(selectedCount, 0);
        setText(String.format("Открыть за %s", NumberUtils.formatPrice(emoji, price, discount)));
    }

    public CompletableFuture<Void> error(String errorMessage) {
        setText(TextUtil.truncateMessage(errorMessage, (int) getSizeX(), false));
        setActiveInstant(false);
        setButtonColor(ButtonColor.RED);

        CompletableFuture<Void> future = new CompletableFuture<>();
        Enginex.getTimerManager().after(3, task -> {
            setActiveInstant(true);
            setButtonColor(ButtonColor.BLUE);
            updateText();
            future.complete(null);
        });

        return future;
    }

}
