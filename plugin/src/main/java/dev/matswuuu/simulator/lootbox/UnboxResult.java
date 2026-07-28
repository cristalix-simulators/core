package dev.matswuuu.simulator.lootbox;

import lombok.Data;

@Data
public class UnboxResult {

    private String errorMessage;

    public UnboxResult(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public boolean isSuccess() {
        return errorMessage == null;
    }

}
