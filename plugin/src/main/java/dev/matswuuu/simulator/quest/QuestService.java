package dev.matswuuu.simulator.quest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QuestService {

    private final List<QuestBranch> branches = new ArrayList<>();

    public List<QuestBranch> getBranches() {
        return Collections.unmodifiableList(branches);
    }

    public void setBranches(List<QuestBranch> branches) {
        this.branches.clear();
        if (branches != null) {
            this.branches.addAll(branches);
        }
    }

}
