package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.reward.RewardDescription;
import lombok.Getter;

import java.util.List;

public class RebirthMenuManager implements Bean {

    @Getter
    private final RebirthMenu menu = new RebirthMenu();

    @Override
    public void init() {
        MessageService.registerListener(
                OpenRebirthMenuPayload.class, "sim:rebirth-m-op",
                payload -> {
                    menu.setCurrentRebirth(payload.getCurrentRebirth());
                    RequirementData mainRequirement = payload.getMainRequirement();
                    if (mainRequirement != null) {
                        menu.setMainRequirement(
                                mainRequirement,
                                payload.getApproximateRebirthLeftMillis()
                        );
                    }

                    boolean canReborn = mainRequirement != null && mainRequirement.getProgress() >= 1;
                    List<RequirementData> requirements = payload.getRequirements();
                    menu.clearRequirements();
                    if (requirements != null) {
                        for (RequirementData requirement : requirements) {
                            if (requirement.getProgress() < 1) {
                                canReborn = false;
                            }

                            menu.addRequirement(requirement);
                        }
                    }
                    menu.setCanReborn(canReborn);

                    List<OpenRebirthMenuPayload.Reward> rewards = payload.getRewards();
                    menu.clearRewards();
                    if (rewards != null) {
                        for (OpenRebirthMenuPayload.Reward reward : rewards) {
                            RewardDescription description = reward.getDescription();
                            menu.addReward(description.getDisplayName(), description.getUpgradedValue());
                        }
                    }

                    menu.open();
                }
        );
    }

}
