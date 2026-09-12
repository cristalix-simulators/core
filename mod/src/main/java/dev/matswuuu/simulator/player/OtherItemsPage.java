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
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.V3;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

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
        menu.addModal(boosterUseModal);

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

//                ConfirmationElement confirmationElement = confirmationModal.getElement();
//                confirmationElement.setMessage(String.format("Вы уверены, что хотите использовать §a«%s?»§r", gameObject.getDisplay()));
//                confirmationElement.setOnClick(confirmed -> {
//                    if (confirmed) {
//                        UseItemPayload payload = new UseItemPayload(gameObject.getName(), new BigNumber(1));
//                        MessageService.get().sendJson(UseItemPayload.CHANNEL, payload);
//                    }
//                });
            });
        }
        return element;
    }

    @Override
    protected List<GameObject> sort(Collection<GameObject> items) {
        return items.stream()
                .sorted(Comparator.comparing(o -> o.getClass().getName())
                        .thenComparing(o -> o instanceof HasRarity ? ((HasRarity) o).getRarity().ordinal() : 0))
                .collect(Collectors.toList());
    }

}
