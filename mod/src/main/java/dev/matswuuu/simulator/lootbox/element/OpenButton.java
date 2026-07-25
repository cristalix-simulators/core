package dev.matswuuu.simulator.lootbox.element;

import dev.matswuuu.simulator.element.donate.DonateModal;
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

            LootBox lootBox = menu.getLootBox();
            if (lootBox.isDonate()) {
                DonateModal donateModal = menu.getDonateModal();
                donateModal.load(lootBox.getDonateProductId(), menu.getSelectedCount());
                donateModal.setOnSuccessPurchase(menu::unbox);
                donateModal.open();
            } else {
                menu.unbox();
            }
        });
    }

    public void updateText() {
        int selectedCount = menu.getSelectedCount();
        if (selectedCount < 1) return;

        LootBox lootBox = menu.getLootBox();
        LootBoxSettings settings = lootBox.getSettings();
        PlayerLootBoxData playerData = menu.getPlayerData();
        BigNumber price = lootBox.getPrice(selectedCount, 0);
        String emoji = settings.getCurrencyEmoji();
        double discount = playerData.getDiscount();
        String formattedPrice = NumberUtils.formatPrice(emoji, price, discount);

        if (!menu.hasSufficientBalance() && !lootBox.isDonate()) {
            setButtonColorInstant(ButtonColor.RED);
            setActiveInstant(false);
            setText(String.format("Недостаточно средств %s", formattedPrice));
            return;
        }

        setActiveInstant(true);
        setButtonColor(ButtonColor.BLUE);
        setText(String.format("Открыть за %s", formattedPrice));
    }

}
