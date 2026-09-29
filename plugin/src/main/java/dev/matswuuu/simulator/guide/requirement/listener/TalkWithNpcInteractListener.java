package dev.matswuuu.simulator.guide.requirement.listener;

import dev.matswuuu.config.wada.dialog.DialogProperties;
import dev.matswuuu.config.wada.vanilladialog.VanillaDialogProperties;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.TalkWithNpcRequirement;
import dev.matswuuu.simulator.guide.requirement.handler.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.mouse.MouseButton;
import gg.cristalix.wada.component.dialog.data.Dialog;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.event.PlayerFlexibleNpcInteractEvent;
import gg.cristalix.wada.component.vanilladialog.data.VanillaDialog;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.function.Consumer;

public class TalkWithNpcInteractListener implements Listener {

    private final GuideService guideService;

    public TalkWithNpcInteractListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @EventHandler
    public void onEvent(PlayerFlexibleNpcInteractEvent event) {
        if (event.getMouseButton() != MouseButton.RIGHT) return;

        Player player = event.getPlayer();
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        GuideState guideState = simulatorPlayer.getGuideState();

        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof TalkWithNpcRequirement talkRequirement)) {
                    continue;
                }
                FlexibleNPC npc = TalkWithNpcRequirementHandler.getNpc(talkRequirement.getNpcKey());
                if (!npc.equals(event.getNpc())) {
                    continue;
                }
                showDialog(player, simulatorPlayer, talkRequirement);
                break;
            }
        });
    }

    private void showDialog(Player player,
                            SimulatorPlayer simulatorPlayer,
                            TalkWithNpcRequirement requirement) {
        Consumer<Player> onClose = _ ->
                simulatorPlayer.getGuideState().addProgress(requirement.getId(), new BigNumber(1));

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

}
