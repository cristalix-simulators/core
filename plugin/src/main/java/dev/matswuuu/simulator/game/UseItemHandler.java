package dev.matswuuu.simulator.game;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.game.payload.UseItemPayload;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.UseItemRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.util.GenericUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public abstract class UseItemHandler<
        T extends SimulatorPlayer,
        O extends GameObject> implements PayloadListener<UseItemPayload> {

    private final SimulatorPlayerService<T> playerService;
    private final MessageService messageService;
    private final RequirementService requirementService;

    public UseItemHandler(SimulatorPlayerService<T> playerService,
                          MessageService messageService,
                          RequirementService requirementService) {
        this.playerService = playerService;
        this.messageService = messageService;
        this.requirementService = requirementService;
    }

    /**
     * @return Used quantity
     */
    protected abstract BigNumber onUseItem(T simulatorPlayer, O gameObject, BigNumber quantity);

    @Override
    public @NotNull Class<UseItemPayload> getPayloadType() {
        return UseItemPayload.class;
    }

    @Override
    public String getChannel() {
        return UseItemPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NotNull Player player, UseItemPayload payload) {
        BigNumber quantity = payload.getQuantity();
        if (quantity.lessThanOrEqual(BigNumber.ZERO)) {
            return;
        }

        T simulatorPlayer = player.getBungeePlayer();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        inventory.<O>getItem(payload.getItemName()).ifPresent(item -> {
            if (GenericUtils.matchByGenericSuperClass(getClass(), simulatorPlayer, item)) {
                BigNumber usedQuantity = onUseItem(simulatorPlayer, item, quantity);
                takeItem(simulatorPlayer, item, usedQuantity);
                if (usedQuantity.greaterThan(BigNumber.ZERO)) {
                    requirementService.callListeners(
                            simulatorPlayer,
                            UseItemRequirement.class,
                            new RequirementListener.Context(Map.of(
                                    UseItemRequirement.QUANTITY, usedQuantity,
                                    UseItemRequirement.ITEM_NAME, payload.getItemName()
                            ))
                    );
                }
                messageService.send(player, UseItemPayload.RESPONSE_CHANNEL,
                        new UseItemPayload(payload.getItemName(), usedQuantity));
            }
        });
    }

    protected void takeItem(T simulatorPlayer,
                            O item,
                            BigNumber quantity) {
        if (quantity.lessThanOrEqual(BigNumber.ZERO)) {
            return;
        }

        if (item instanceof CountableItem countableItem) {
            if (quantity.greaterThanOrEqual(countableItem.getQuantity())) {
                playerService.takeItem(simulatorPlayer, item);
            } else {
                countableItem.setQuantity(countableItem.getQuantity().subtract(quantity));
            }
        } else {
            playerService.takeItem(simulatorPlayer, item);
        }
    }

}
