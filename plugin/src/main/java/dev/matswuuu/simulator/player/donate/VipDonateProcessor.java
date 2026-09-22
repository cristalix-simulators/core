package dev.matswuuu.simulator.player.donate;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.vip.VipService;
import dev.matswuuu.simulator.vip.config.VipConfig;

import java.time.Duration;

public class VipDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private final ConfigSupplier<VipConfig> vipConfig;
    private final VipService vipService;

    public VipDonateProcessor(ConfigSupplier<VipConfig> vipConfig,
                              VipService vipService) {
        this.vipConfig = vipConfig;
        this.vipService = vipService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        return vipConfig.get().getPeriods().containsKey(purchaseData.id());
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer, PurchaseData<Void> purchaseData) {
        Duration period = vipConfig.get().getPeriods().get(purchaseData.id());
        long base = Math.max(System.currentTimeMillis(), simulatorPlayer.getVipEndTime());
        simulatorPlayer.setVipEndTime(base + period.multipliedBy(purchaseData.count()).toMillis());
        vipService.initVip(simulatorPlayer);
    }

}
