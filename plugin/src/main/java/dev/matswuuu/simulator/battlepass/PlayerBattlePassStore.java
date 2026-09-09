package dev.matswuuu.simulator.battlepass;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class PlayerBattlePassStore {

    /**
     * row = BattlePassQuestCategory#getId()
     * column = Requirement#getId()
     * value = progress
     */
    private Table<String, String, BigNumber> questProgress = HashBasedTable.create();
    private int level = 1;
    private int xp;
    private boolean premium;

    public BigNumber getProgress(String categoryId, String requirementId) {
        BigNumber progress = questProgress.get(categoryId, requirementId);
        return progress == null ? BigNumber.ZERO : progress;
    }

    public void addProgress(String categoryId, String requirementId, BigNumber amount) {
        BigNumber progress = questProgress.get(categoryId, requirementId);
        if (progress == null) {
            questProgress.put(categoryId, requirementId, amount.copy());
        } else {
            progress.add(amount);
        }
    }

}
