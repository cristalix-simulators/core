package dev.matswuuu.simulator.vip;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import ru.cristalix.core.tab.IConstantTabView;
import ru.cristalix.core.tab.ITabService;

public class VipService {

    private final ITabService tabService;

    public VipService(ITabService tabService) {
        this.tabService = tabService;
    }

    public void initVip(SimulatorPlayer simulatorPlayer) {
        IConstantTabView tabView = tabService.createConstantTabView();
        tabView.addPrefix(new VipTabPrefix());
        tabService.setTabView(simulatorPlayer.getId(), tabView);
        tabService.update(simulatorPlayer.getPlayer());
    }

}
