package dev.matswuuu.simulator.player;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.booster.BoosterUseModal;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.number.BigNumber;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.V3;

public class OtherItemsPage extends SelectablePage<GameObject> {

    private static final String PAGE_ID = "other";

    protected final ConfirmationModal confirmationModal;
    protected final BoosterUseModal boosterUseModal;

    public OtherItemsPage(InventoryMenu menu) {
        super(menu, PAGE_ID, "Прочее");
        iconElement.getDisplay()
                .setTexture(SimulatorTexture.INVENTORY_OTHER)
                .setSize(new V3(48, 48));
        emptyTextElement.setValue("Здесь будут остальные Ваши предметы");

        ConfirmationElement confirmationElement = new ConfirmationElement();
        this.confirmationModal = new ConfirmationModal(confirmationElement);
        menu.addModal(confirmationModal);

        this.boosterUseModal = new BoosterUseModal();
        boosterUseModal.setOnUsed(this::refresh);
        menu.addModal(boosterUseModal);

        limitText.setEnabled(false);
        setSelectionEnabled(false);
        setDeletionEnabled(false);
        setLockEnabled(false);
    }

    @Override
    protected SelectableItemElement<GameObject> createElement(GameObject gameObject) {
        SelectableItemElement<GameObject> element = new SelectableItemElement<>(this, gameObject);
        if (gameObject instanceof BoosterItem) {
            element.registerEvent(ButtonLeftActionEvent.class, event -> {
                boosterUseModal.setBooster((BoosterItem) gameObject);
                boosterUseModal.open();
            });
        }
        return element;
    }

}
