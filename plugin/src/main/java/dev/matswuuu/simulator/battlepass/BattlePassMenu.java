package dev.matswuuu.simulator.battlepass;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.wada.battlepass.BattlePassProperties;
import dev.matswuuu.simulator.battlepass.config.BattlePassConfig;
import dev.matswuuu.simulator.battlepass.config.BattlePassLevel;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.context.BattlePassRequirementContext;
import dev.matswuuu.simulator.util.Description;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.economy.TimePeriod;
import gg.cristalix.wada.component.menu.battlepass.common.BattlePass;
import gg.cristalix.wada.component.menu.battlepass.common.BattlePassProgress;
import gg.cristalix.wada.component.menu.battlepass.data.quest.Quest;
import gg.cristalix.wada.component.menu.battlepass.data.quest.QuestCategory;
import jakarta.validation.Valid;

import java.time.Duration;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public class BattlePassMenu {

    private final RequirementService requirementService;
    private final BattlePassService battlePassService;
    private final DonateService donateService;
    private final ConfigSupplier<BattlePassConfig> battlePassConfig;

    public BattlePassMenu(RequirementService requirementService,
                          BattlePassService battlePassService,
                          DonateService donateService,
                          ConfigSupplier<BattlePassConfig> battlePassConfig) {
        this.requirementService = requirementService;
        this.battlePassService = battlePassService;
        this.donateService = donateService;
        this.battlePassConfig = battlePassConfig;
    }

    private BattlePassProgress getProgress(SimulatorPlayer simulatorPlayer) {
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
        BattlePassLevel level = battlePassService.getLevel(battlePassStore.getLevel());

        return BattlePassProgress.builder()
                .level(battlePassStore.getLevel())
                .maxLevel(battlePassService.getMaxLevel())
                .experience(battlePassStore.getXp())
                .maxExperience(level.getRequiredXp())
                .build();
    }

    public Quest getQuest(SimulatorPlayer simulatorPlayer,
                          BattlePassQuestCategory category,
                          BattlePassQuest quest) {
        BattlePassRequirementContext context = new BattlePassRequirementContext(simulatorPlayer, category, quest);
        Requirement requirement = quest.getRequirement();
        Description description = requirementService.getDescription(context, requirement);
        BigNumber required = requirementService.getRequired(context, requirement);
        BigNumber completed = requirementService.getCompleted(context, requirement);

        return Quest.builder()
                .description(description.getDisplayName())
                .currentProgress(completed.toInt())
                .maxProgress(required.toInt())
                .rewardExp(quest.getXpReward())
                .build();
    }

    public QuestCategory getQuestCategory(SimulatorPlayer simulatorPlayer,
                                          BattlePassQuestCategory category) {
        Duration updateInterval = category.getUpdateInterval();
        List<Quest> quests = category.getQuests().stream()
                .map(quest -> getQuest(simulatorPlayer, category, quest))
                .toList();
        return QuestCategory.builder()
                .key(category.getId())
                .displayName(category.getDisplayName())
                .updateTime(new TimePeriod(
                        battlePassService.getPreviousQuestsUpdate(updateInterval),
                        battlePassService.getNextQuestsUpdate(updateInterval)
                ))
                .quests(quests)
                .build();
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        BattlePassConfig config = battlePassConfig.get();
        PlayerBattlePassStore battlePassStore = simulatorPlayer.getBattlePassStore();
        BattlePassProgress progress = getProgress(simulatorPlayer);
        BattlePassProperties menuProperties = config.getMenu();
        List<BattlePassLevel> levels = config.getLevels();

        BattlePass menu = menuProperties.battlePass()
                // Progress
                .level(progress.getLevel())
                .maxLevel(progress.getMaxLevel())
                .experience(progress.getExperience())
                .maxExperience(progress.getMaxExperience())
                // Economy
                .discountPercent(donateService.getDiscount(simulatorPlayer) * 100)
                // Reward
                .defaultRewards(
                        IntStream.range(0, levels.size())
                                .mapToObj(i -> levels.get(i).createDefault(i))
                                .toList()
                )
                .premiumRewards(
                        IntStream.range(0, levels.size())
                                .mapToObj(i -> levels.get(i).createPremium(i))
                                .toList()
                )
                // Quests
                .questCategories(
                        config.getQuestCategories().stream()
                                .sorted(Comparator.comparing(BattlePassQuestCategory::getUpdateInterval).reversed())
                                .map(category -> getQuestCategory(simulatorPlayer, category))
                                .toList()
                )
                .purchased(battlePassStore.isPremium())
                .build();

        Wada.get().getMenuManager().open(menu, simulatorPlayer.getPlayer());
    }

}
