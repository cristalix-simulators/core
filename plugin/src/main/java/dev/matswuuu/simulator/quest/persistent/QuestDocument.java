package dev.matswuuu.simulator.quest.persistent;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.QuestData;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Data
public class QuestDocument {

    private String id;
    private Map<String, BigNumber> requirementsProgress = new HashMap<>();

    public static QuestDocument from(QuestData questData) {
        QuestDocument document = new QuestDocument();
        document.setId(questData.getId());
        document.setRequirementsProgress(new HashMap<>(questData.getRequirementsProgress()));
        return document;
    }

    public static QuestData to(QuestDocument document) {
        QuestData questData = new QuestData();
        questData.setId(document.getId());
        questData.setRequirementsProgress(new HashMap<>(document.getRequirementsProgress()));
        return questData;
    }

}
