package dev.matswuuu.simulator.rank;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rank.RankMenuPayload.ConditionData;
import dev.matswuuu.simulator.rank.RankMenuPayload.RankData;
import dev.matswuuu.simulator.rank.RankMenuPayload.RankState;
import dev.matswuuu.simulator.rank.config.RankCondition;
import dev.matswuuu.simulator.rank.config.RankLevel;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.RequirementService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The rank menu, as the server sends it.
 *
 * <p>The menu is built out of the conditions the config has and the rank the player reached
 * on each of them. The client asks for another condition when the player picks one in the
 * list on the left, and the ranks of that condition come back on their own.
 */
public class RankMenu {

    /**
     * How many conditions one batch carries. The client asks for the next batch when it
     * scrolls to the end of the list it has.
     */
    private static final int PAGE_SIZE = 10;

    private final RankService rankService;
    private final RequirementService requirementService;
    private final MessageService messageService;

    public RankMenu(RankService rankService,
                    RequirementService requirementService,
                    MessageService messageService) {
        this.rankService = rankService;
        this.requirementService = requirementService;
        this.messageService = messageService;
    }

    /**
     * Opens the menu on the first condition.
     */
    public void open(SimulatorPlayer simulatorPlayer) {
        open(simulatorPlayer, null);
    }

    /**
     * Opens the menu on a condition. An unknown condition opens the first one.
     */
    public void open(SimulatorPlayer simulatorPlayer, String conditionId) {
        messageService.send(
                simulatorPlayer.getPlayer(),
                RankMenuPayload.OPEN_RANK_MENU,
                buildPayload(simulatorPlayer, 0, 0, conditionId));
    }

    /**
     * Answers the client that scrolled the list of conditions.
     *
     * @param offset     the batch of conditions the client asks for
     * @param requestId  the request the answer belongs to
     */
    public void load(SimulatorPlayer simulatorPlayer, int offset, int requestId) {
        messageService.send(
                simulatorPlayer.getPlayer(),
                RankMenuPayload.RESPONSE_RANK_MENU,
                buildPayload(simulatorPlayer, offset, requestId, null));
    }

    /**
     * Builds the menu: the batch of conditions the client asks for, and the ranks of the
     * condition it has picked.
     *
     * <p>The conditions are cut into batches here, but not filtered: the name of a condition
     * is a localization key, and the server does not know the language the player reads it
     * in, so it cannot tell which of them the text in the search field asks for. The client
     * filters what it has.
     */
    private RankMenuPayload buildPayload(SimulatorPlayer simulatorPlayer,
                                          int offset,
                                          int requestId,
                                          String conditionId) {
        Map<String, RankProgress> progressByCondition = new LinkedHashMap<>();
        List<ConditionData> conditions = new ArrayList<>();
        for (RankCondition condition : rankService.getConditions()) {
            RankProgress progress = rankService.getProgress(simulatorPlayer, condition);
            progressByCondition.put(condition.getId(), progress);
            conditions.add(toConditionData(simulatorPlayer, progress, condition));
        }

        RankCondition selected = resolveCondition(conditionId);
        int total = conditions.size();
        int from = Math.clamp(offset, 0, total);
        int to = Math.min(from + PAGE_SIZE, total);

        RankMenuPayload payload = new RankMenuPayload();
        payload.setRequestId(requestId);
        payload.setConditions(new ArrayList<>(conditions.subList(from, to)));
        payload.setTotal(total);
        payload.setOffset(from);
        payload.setSelectedCondition(selected == null ? null : selected.getId());
        return payload;
    }

    private RankCondition resolveCondition(String conditionId) {
        List<RankCondition> conditions = rankService.getConditions();
        if (conditions.isEmpty()) {
            return null;
        }
        if (conditionId == null) {
            return conditions.get(0);
        }
        return rankService.getCondition(conditionId).orElse(conditions.get(0));
    }

    private ConditionData toConditionData(SimulatorPlayer simulatorPlayer,
                                          RankProgress progress,
                                          RankCondition condition) {
        RankLevel currentLevel = progress.currentLevel();

        ConditionData data = new ConditionData();
        data.setId(condition.getId());
        data.setDisplayName(condition.getDisplayName());
        data.setDisplay(condition.getDisplay());
        data.setRank(currentLevel == null ? 0 : currentLevel.getRank());
        data.setRankName(currentLevel == null ? condition.getUnrankedName() : currentLevel.getDisplayName());
        data.setProgress(progress.progress());
        data.setProgressText(progressText(progress.completed(), requiredOf(progress), progress.progress()));
        data.setRanks(toRanks(progress, condition, requirementDescription(simulatorPlayer, condition)));
        return data;
    }

    private List<RankData> toRanks(RankProgress progress, RankCondition condition, RequirementDescription description) {
        BigNumber completed = progress.completed();

        List<RankData> ranks = new ArrayList<>();
        for (RankLevel level : condition.getRanks()) {
            boolean obtained = completed.greaterThanOrEqual(level.getRequired());
            boolean next = !obtained && ranks.stream().noneMatch(rank -> rank.getState() == RankState.NEXT);
            RankState state = obtained ? RankState.OBTAINED : (next ? RankState.NEXT : RankState.LOCKED);

            RankData data = new RankData();
            data.setRank(level.getRank());
            data.setDisplayName(level.getDisplayName());
            data.setState(state);
            data.setDisplay(level.getDisplay());
            data.setRequirement(toRequirementData(level, completed, state, description));
            data.setBonusStat(level.getBonusStat());
            ranks.add(data);
        }
        return ranks;
    }

    /**
     * What a rank asks for and how far the player got towards it.
     */
    private static RequirementData toRequirementData(RankLevel level,
                                                     BigNumber completed,
                                                     RankState state,
                                                     RequirementDescription description) {
        double progress = switch (state) {
            case OBTAINED -> 1;
            case LOCKED -> 0;
            default -> Math.clamp(completed.divide(level.getRequired()).toDouble(), 0, 1);
        };

        RequirementData data = new RequirementData();
        data.setDescription(description);
        data.setRequired(level.getRequired());
        data.setCompleted(completed);
        data.setProgress(progress);
        return data;
    }

    /**
     * What every rank of a condition asks for: the description of the requirement that drives
     * the condition, or an empty description when the condition has none.
     */
    private RequirementDescription requirementDescription(SimulatorPlayer simulatorPlayer, RankCondition condition) {
        if (condition.getRequirement() == null) {
            return new RequirementDescription();
        }
        RankRequirementContext context = new RankRequirementContext(simulatorPlayer, condition);
        RequirementDescription description = requirementService.getDescription(context, condition.getRequirement());
        return description == null ? new RequirementDescription() : description;
    }

    /**
     * The line that shows how far the player got.
     */
    private static String progressText(BigNumber completed, BigNumber required, double progress) {
        if (progress >= 1) {
            return SimulatorI18n.of(SimulatorI18n.PROGRESS_COMPLETE, required.getFormatted());
        }
        return SimulatorI18n.of(
                SimulatorI18n.PROGRESS_INCOMPLETE,
                completed.getFormatted(),
                required.getFormatted());
    }

    /**
     * What the rank the player is working on asks for, or the amount they have when they
     * reached them all.
     */
    private static BigNumber requiredOf(RankProgress progress) {
        RankLevel nextLevel = progress.nextLevel();
        if (nextLevel != null) {
            return nextLevel.getRequired();
        }
        RankLevel currentLevel = progress.currentLevel();
        return currentLevel == null ? BigNumber.ZERO : currentLevel.getRequired();
    }

}
