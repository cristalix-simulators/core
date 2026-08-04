package dev.matswuuu.simulator.upgradetree;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;

public class TreeManager implements Bean {

    private TreeData data;
    private TreeMenu menu;

    @Override
    public void init() {
        MessageService.registerListener(
                UpgradeTreePayload.class, UpgradeTreePayload.OPEN_CHANNEL,
                payload -> {
                    this.data = new TreeData(payload.getNodes(), payload.isColoredNodes(), payload.getDescription());
                    this.menu = new TreeMenu(this.data);
                    this.menu.open();
                }
        );
        MessageService.registerListener(
                UpgradeTreePayload.class, UpgradeTreePayload.STATE_CHANNEL,
                payload -> {
                    if (this.menu != null) {
                        this.menu.updateState(payload);
                    }
                }
        );
    }

}