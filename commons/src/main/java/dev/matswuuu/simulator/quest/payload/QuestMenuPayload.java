package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.quest.QuestBranch;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class QuestMenuPayload {

    public static final String OPEN_MENU = "sim:quest-open";

    private List<QuestBranch> branches;

}
