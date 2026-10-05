package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.reward.RewardDescription;

import java.util.List;

public class RebirthMenuManager implements Bean {

    private final RebirthMenu rebirthMenu = new RebirthMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenRebirthMenuPayload.class, "sim:rebirth-m-op",
                payload -> {
                    rebirthMenu.setCurrentRebirth(payload.getCurrentRebirth());
                    RequirementData mainRequirement = payload.getMainRequirement();
                    if (mainRequirement != null) {
                        rebirthMenu.setMainRequirement(
                                mainRequirement.getDescription().getDisplayName(),
                                mainRequirement.getProgress(),
                                payload.getApproximateRebirthLeftMillis()
                        );
                    }

                    boolean canReborn = mainRequirement != null && mainRequirement.getProgress() >= 1;
                    List<RequirementData> requirements = payload.getRequirements();
                    rebirthMenu.clearRequirements();
                    for (RequirementData requirement : requirements) {
                        if (requirement.getProgress() < 1) {
                            canReborn = false;
                        }

                        RequirementDescription description = requirement.getDescription();
                        rebirthMenu.addRequirement(
                                description.getDisplayName(),
                                requirement.getProgress()
                        );
                    }
                    rebirthMenu.setCanReborn(canReborn);

                    List<OpenRebirthMenuPayload.Reward> rewards = payload.getRewards();
                    rebirthMenu.clearRewards();
                    for (OpenRebirthMenuPayload.Reward reward : rewards) {
                        RewardDescription description = reward.getDescription();
                        rebirthMenu.addReward(description.getDisplayName(), description.getUpgradedValue());
                    }

                    rebirthMenu.open();
                }
        );
    }

}
