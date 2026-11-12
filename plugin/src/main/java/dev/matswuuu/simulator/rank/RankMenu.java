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
import dev.matswuuu.simulator.util.NumberUtils;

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
    private final MessageService messageService;

    public RankMenu(RankService rankService, MessageService messageService) {
        this.rankService = rankService;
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
            conditions.add(toConditionData(progress, condition));
        }

        RankCondition selected = resolveCondition(conditionId);
        int total = conditions.size();
        int from = Math.min(Math.max(offset, 0), total);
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

    private ConditionData toConditionData(RankProgress progress, RankCondition condition) {
        RankLevel currentLevel = progress.currentLevel();

        ConditionData data = new ConditionData();
        data.setId(condition.getId());
        data.setDisplayName(condition.getDisplayName());
        data.setDisplay(condition.getDisplay());
        data.setMetric(condition.getMetric());
        data.setRank(currentLevel == null ? 0 : currentLevel.getRank());
        data.setRankName(currentLevel == null ? condition.getUnrankedName() : currentLevel.getDisplayName());
        data.setBonus(formatBonus(currentLevel == null ? 0 : currentLevel.getBonus()));
        data.setProgress(progress.progress());
        data.setProgressText(progressText(progress.completed(), requiredOf(progress), progress.progress()));
        data.setRanks(toRanks(progress, condition));
        return data;
    }

    private List<RankData> toRanks(RankProgress progress, RankCondition condition) {
        BigNumber completed = progress.completed();

        List<RankData> ranks = new ArrayList<>();
        for (RankLevel level : condition.getRanks()) {
            boolean obtained = completed.greaterThanOrEqual(level.getRequired());
            boolean next = !obtained && ranks.stream().noneMatch(rank -> rank.getState() == RankState.NEXT);
            RankState state = obtained ? RankState.OBTAINED : (next ? RankState.NEXT : RankState.LOCKED);

            RankData data = new RankData();
            data.setRank(level.getRank());
            data.setState(state);
            data.setDisplay(level.getDisplay());
            data.setRequirement(requirement(condition, level, state));
            data.setBonus(formatBonus(level.getBonus()));
            data.setProgress(progress(completed, level.getRequired(), state));
            data.setProgressText(progressText(completed, level.getRequired(), data.getProgress()));
            ranks.add(data);
        }
        return ranks;
    }

    /**
     * What a rank asks for. A rank the player reached reads as the amount it took, a rank
     * that is still ahead reads as the thing to do.
     */
    private static String requirement(RankCondition condition, RankLevel level, RankState state) {
        String amount = level.getRequired().getFormattedWithDots();
        String unit = SimulatorI18n.of(condition.getUnit());
        if (state == RankState.OBTAINED) {
            return SimulatorI18n.of(SimulatorI18n.RANK_REQUIREMENT_REACHED, amount, unit);
        }
        return SimulatorI18n.of(SimulatorI18n.RANK_REQUIREMENT_GROW, amount, unit);
    }

    /**
     * The bonus a rank grants, as it is written next to it.
     */
    private static String formatBonus(double bonus) {
        return "+%s%%".formatted(NumberUtils.prettyFormat(bonus));
    }

    /**
     * How far the player got towards a rank.
     */
    private static double progress(BigNumber completed, BigNumber required, RankState state) {
        switch (state) {
            case OBTAINED:
                return 1;
            case LOCKED:
                return 0;
            default:
                if (required.toDouble() <= 0) {
                    return 1;
                }
                double progress = completed.toDouble() / required.toDouble();
                return Math.min(1, Math.max(0, progress));
        }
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
