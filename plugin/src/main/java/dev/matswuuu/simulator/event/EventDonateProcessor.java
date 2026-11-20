package dev.matswuuu.simulator.event;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.donate.DonateProcessor;
import dev.matswuuu.simulator.donate.PurchaseData;
import dev.matswuuu.simulator.donate.PurchaseStatus;
import dev.matswuuu.simulator.player.SimulatorPlayer;

public class EventDonateProcessor implements DonateProcessor<SimulatorPlayer, Void> {

    private final EventService eventService;

    public EventDonateProcessor(EventService eventService) {
        this.eventService = eventService;
    }

    @Override
    public boolean supports(SimulatorPlayer simulatorPlayer,
                            PurchaseData<Void> purchaseData) {
        return eventService.getEventProperties(purchaseData.id()).isPresent();
    }

    @Override
    public PurchaseStatus canPurchase(SimulatorPlayer simulatorPlayer,
                                      PurchaseData<Void> purchaseData) {
        if (eventService.getActiveEvent(purchaseData.id()).isPresent()) {
            return PurchaseStatus.denied(SimulatorI18n.EVENT_ALREADY_RUNNING);
        }
        return PurchaseStatus.allowed();
    }

    @Override
    public void process(SimulatorPlayer simulatorPlayer,
                        PurchaseData<Void> purchaseData) {
        eventService.startEvent(eventService.requireEventProperties(purchaseData.id()));
    }

}
