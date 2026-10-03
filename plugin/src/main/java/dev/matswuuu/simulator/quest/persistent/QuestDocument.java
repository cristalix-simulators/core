package dev.matswuuu.simulator.quest.persistent;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.quest.QuestData;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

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
        // Defends the same way PlayerQuestStoreDocument#to defends its own set: deserialisation runs
        // this field initialiser for an absent "requirementsProgress" key, so only a hand-edited or
        // corrupt document carries an explicit null — and new HashMap<>(null) would throw out of the
        // player load listener, which kicks on any exception. #from is the only writer and never emits
        // it. An absent map means no recorded progress, which is exactly what the initialiser holds.
        questData.setRequirementsProgress(document.getRequirementsProgress() == null
                ? new HashMap<>()
                : new HashMap<>(document.getRequirementsProgress()));
        return questData;
    }

}
