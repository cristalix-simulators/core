package dev.matswuuu.simulator.lootbox;

import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.NumberUtils;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;

public class OpenButton extends Button {

    private final LootBoxMenu menu;

    public OpenButton(LootBoxMenu menu) {
        this.menu = menu;

        registerEvent(ButtonLeftActionEvent.class, event -> {
            if (menu.isUnboxing()) return;

            menu.setWithKey(false);
            LootBox lootBox = menu.getLootBox();
            if (lootBox.isDonate()) {
                DonateModal donateModal = menu.getDonateModal();
                // Confirmation only: `menu::unbox` is what charges the player, server-side, inside
                // the roll. Buying from the modal as well would bill the same loot box twice.
                donateModal.load(lootBox.getDonateProductId(), menu.getSelectedCount(), true);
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
            setButtonColorInstant(AbstractMenu.DANGER_BUTTON);
            setActiveInstant(false);
            setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_INSUFFICIENT_FUNDS, formattedPrice));
            return;
        }

        if (menu.isUnboxing()) {
            setButtonColor(AbstractMenu.PRIMARY_BUTTON);
            setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_OPEN_FOR, formattedPrice));
            setActiveInstant(false);
            return;
        }

        setActiveInstant(true);
        setButtonColor(AbstractMenu.PRIMARY_BUTTON);
        setText(SimulatorI18n.of(SimulatorI18n.LOOTBOX_OPEN_FOR, formattedPrice));
    }

}
