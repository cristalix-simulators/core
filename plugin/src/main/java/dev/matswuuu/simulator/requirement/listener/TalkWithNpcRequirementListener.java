package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.config.wada.dialog.DialogProperties;
import dev.matswuuu.config.wada.vanilladialog.VanillaDialogProperties;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.world.TalkWithNpcRequirementHandler;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.mouse.MouseButton;
import gg.cristalix.wada.component.dialog.data.Dialog;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import gg.cristalix.wada.component.vanilladialog.data.VanillaDialog;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class TalkWithNpcRequirementListener
        extends AbstractRequirementListener<RequirementContext> implements Listener {

    private final Set<Function<SimulatorPlayer, RequirementContext>> contextProviders = new HashSet<>();
    private final RequirementService requirementService;

    public TalkWithNpcRequirementListener(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    public void addContextProvider(Function<SimulatorPlayer, RequirementContext> provider) {
        contextProviders.add(provider);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String npcKey = context.getData(TalkWithNpcRequirement.NPC_KEY);
        return requirement instanceof TalkWithNpcRequirement talkWithNpcRequirement
                && Objects.equals(talkWithNpcRequirement.getNpcKey(), npcKey);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(TalkWithNpcRequirement.COUNT);
    }

    private <C extends PlayerRequirementContext> void tryShowDialog(FlexibleNPC npc,
                                                                    C context,
                                                                    Delegate<C> delegate) {
        for (Requirement requirement : delegate.getRequirements(context)) {
            if (!(requirement instanceof TalkWithNpcRequirement talkRequirement)) {
                continue;
            }

            FlexibleNPC requiredNpc = TalkWithNpcRequirementHandler.getNpc(talkRequirement.getNpcKey());
            if (!requiredNpc.equals(npc)) {
                continue;
            }

            showDialog(context, talkRequirement);
            break;
        }
    }

    private <C extends PlayerRequirementContext> void showDialog(C context,
                                                                  TalkWithNpcRequirement requirement) {
        Player player = context.getSimulatorPlayer().getPlayer();
        Consumer<Player> onClose = _ ->
                requirementService.callListeners(
                        context,
                        TalkWithNpcRequirement.class,
                        new RequirementListener.Context(Map.of(
                                TalkWithNpcRequirement.NPC_KEY, requirement.getNpcKey(),
                                TalkWithNpcRequirement.COUNT, new BigNumber(1)))
                );

        DialogProperties dialogProperties = requirement.getDialog();
        if (dialogProperties != null) {
            Dialog dialog = dialogProperties.create(onClose, null);
            Wada.get().getDialogManager().show(dialog, player);
            return;
        }

        VanillaDialogProperties vanillaDialogProperties = requirement.getVanillaDialog();
        if (vanillaDialogProperties != null) {
            VanillaDialog vanillaDialog = vanillaDialogProperties.create(onClose, null, null);
            Wada.get().getVanillaDialogManager().show(vanillaDialog, player);
            return;
        }

        throw new IllegalStateException(
                "TalkWithNpcRequirement %s has neither dialog nor vanillaDialog".formatted(requirement.getId()));
    }

    @SuppressWarnings("unchecked")
    @EventHandler
    public <C extends PlayerRequirementContext> void onEvent(PlayerFlexibleNpcInteractEvent event) {
        if (event.getMouseButton() != MouseButton.RIGHT) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        FlexibleNPC npc = event.getNpc();

        for (var contextProvider : contextProviders) {
            C context = (C) contextProvider.apply(simulatorPlayer);
            // A context only carries progress when a delegate was registered for it. Domains
            // without a delegate are skipped instead of failing the whole interaction.
            this.<C>findDelegate(context)
                    .ifPresent(delegate -> tryShowDialog(npc, context, delegate));
        }
    }

}
