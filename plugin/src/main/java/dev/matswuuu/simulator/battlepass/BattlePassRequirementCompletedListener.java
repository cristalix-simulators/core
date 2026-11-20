package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementCompletedListener;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.util.Humanizer;
import dev.matswuuu.simulator.vip.config.VipConfig;

import java.util.List;

/**
 * Pays a battle pass quest's xp the moment its requirement is satisfied.
 *
 * <p>Driven by the crossing reported by {@code AbstractRequirementListener}, so it runs once per quest
 * that finishes rather than once per credit: a requirement already past its target does not cross
 * again, which is what keeps a repeatable step from paying twice.
 *
 * <p>Completion is read back through {@link RequirementService#isRequirementCompleted} rather than
 * taken from the fact that this was called, so the xp the menu advertises and the xp paid out are
 * answered by one call. That read is the very same one the bracket has already made twice on this
 * pair, so it carries no target of its own to guard against.
 *
 * <p>The amount comes from the context's own quest rather than from a lookup by requirement id: a
 * battle pass quest declares exactly one requirement, so the requirement that was credited and the
 * quest that owns it cannot come apart, and a reload must not change what an already-completed quest
 * pays in xp. {@code xpReward} is {@code @Positive}, so a validated config never reaches here with a
 * grant of nothing. The level targets the xp is rolled against are the opposite case and are read live
 * on every grant, so a reload that retunes them takes effect on the next quest rather than only after
 * a re-login.
 */
public class BattlePassRequirementCompletedListener
        implements RequirementCompletedListener<BattlePassRequirementContext> {

    private final ConfigSupplier<BattlePassConfig> battlePassConfig;
    private final ConfigSupplier<VipConfig> vipConfig;

    public BattlePassRequirementCompletedListener(ConfigSupplier<BattlePassConfig> battlePassConfig,
                                                  ConfigSupplier<VipConfig> vipConfig) {
        this.battlePassConfig = battlePassConfig;
        this.vipConfig = vipConfig;
    }

    @Override
    public void onRequirementCompleted(BattlePassRequirementContext context,
                                       Requirement requirement) {
        BattlePassQuest quest = context.getQuest();
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();

        double xpMultiplier = simulatorPlayer.isVip()
                ? 1 + vipConfig.get().getBattlePassXpBonusMultiplier()
                : 1;
        int xpReward = (int) (quest.getXpReward() * xpMultiplier);

        BattlePassConfig config = battlePassConfig.get();
        List<BattlePassLevel> levels = config.getLevels();
        if (xpReward > 0 && !levels.isEmpty()) { // Clamped because `level` indexes the level list from one, and the store's level is settable.
            int level = Math.max(1, battlePassStore.getLevel());
            int balance = battlePassStore.getXp() + xpReward;
            while (level < levels.size() && balance >= levels.get(level - 1).getRequiredXp()) {
                balance -= levels.get(level - 1).getRequiredXp();
                level++;
            }
            battlePassStore.setLevel(level);
            battlePassStore.setXp(level < levels.size() ? balance : 0);
        }


        NotificationService.success(
                simulatorPlayer,
                SimulatorI18n.BATTLEPASS_XP_RECEIVED,
                xpReward,
                Humanizer.plural(
                        xpReward,
                        SimulatorI18n.of(SimulatorI18n.BATTLEPASS_XP_UNIT_ONE),
                        SimulatorI18n.of(SimulatorI18n.BATTLEPASS_XP_UNIT_MANY),
                        SimulatorI18n.of(SimulatorI18n.BATTLEPASS_XP_UNIT_MANY)
                )
        );
    }

}
