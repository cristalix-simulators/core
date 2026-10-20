package dev.matswuuu.simulator.requirement;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class RequirementData {

    private RequirementDescription description;
    private BigNumber required;
    private BigNumber completed;
    private double progress;

    public String getProgressText() {
        if (progress >= 1) {
            return SimulatorI18n.of(SimulatorI18n.PROGRESS_COMPLETE, required.getFormatted());
        } else {
            return SimulatorI18n.of(
                    SimulatorI18n.PROGRESS_INCOMPLETE,
                    completed.getFormatted(),
                    required.getFormatted());
        }
    }

    public String getEmoji() {
        return progress >= 1 ? "§a\uE3F2§r" : "§c\uE3FB§r";
    }

}
