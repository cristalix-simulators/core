package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;

import java.util.List;

public class RebirthMenuManager implements Bean {

    private final RebirthMenu rebirthMenu = new RebirthMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenRebirthMenuPayload.class, "sim:rebirth-m-op",
                payload -> {
                    rebirthMenu.setCurrentRebirth(payload.getCurrentRebirth());
                    OpenRebirthMenuPayload.Requirement mainRequirement = payload.getMainRequirement();
                    if (mainRequirement != null) {
                        rebirthMenu.setMainRequirement(mainRequirement.getDetails(),
                                mainRequirement.getProgress(), payload.getApproximateRebirthLeftMillis());
                    }

                    boolean canReborn = mainRequirement != null && mainRequirement.getProgress() >= 1;
                    List<OpenRebirthMenuPayload.Requirement> requirements = payload.getRequirements();
                    rebirthMenu.clearRequirements();
                    for (OpenRebirthMenuPayload.Requirement requirement : requirements) {
                        if (requirement.getProgress() < 1) {
                            canReborn = false;
                        }
                        rebirthMenu.addRequirement(requirement.getDisplayName(), requirement.getDetails(), requirement.getProgress());
                    }
                    rebirthMenu.setCanReborn(canReborn);

                    List<OpenRebirthMenuPayload.Upgrade> upgrades = payload.getUpgrades();
                    rebirthMenu.clearUpgrades();
                    for (OpenRebirthMenuPayload.Upgrade upgrade : upgrades) {
                        rebirthMenu.addUpgrade(upgrade.getDisplayName(), upgrade.getDisplayValue());
                    }

                    rebirthMenu.open();
                }
        );
    }

}
