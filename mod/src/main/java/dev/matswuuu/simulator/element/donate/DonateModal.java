package dev.matswuuu.simulator.element.donate;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.donate.payload.BuyDonateProductPayload;
import dev.matswuuu.simulator.donate.payload.GetDonatePurchaseStatePayload;
import dev.matswuuu.simulator.donate.payload.RequestDonateProductPayload;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.Display;
import gg.cristalix.enginex.element.carved.Payment;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.sound.Sound;
import gg.cristalix.enginex.sound.SoundPlayer;
import gg.cristalix.enginex.util.TextUtil;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Setter
public class DonateModal extends AbstractModal {

    private final ConfirmationElement confirmationElement;
    private final Payment paymentElement;

    private String productId;
    private int count;
    private String requestChannel = "sim:donate-buy";
    private Supplier<Object> requestPaylodSupplier = () -> new BuyDonateProductPayload(productId, count);
    /**
     * Whether confirming only runs {@link #onSuccessPurchase} instead of buying the product here.
     *
     * <p>For an action that charges the player itself, buying from this modal as well would charge
     * twice for one click: the loot box open is the case, its price is billed by the roll the
     * confirmation triggers, and this modal exists to show that price and take the confirmation
     * before it.
     *
     * <p>Set per {@link #load} rather than once, because one modal instance is reused for both roles:
     * opening a loot box confirms without buying, while buying an option (x3/x5/fast/auto) through
     * the very same modal does buy.
     */
    private boolean confirmOnly;
    private Runnable onSuccessPurchase;

    @Getter
    private String displayName;
    @Getter
    private int price;
    @Getter
    private double discount;
    @Getter
    private int playerBalance;

    public DonateModal() {
        this.confirmationElement = new ConfirmationElement();
        confirmationElement.setCloseOnConfirmClick(false);

        this.paymentElement = new Payment()
                .setColor(AbstractMenu.BACKGROUND_COLOR);
        paymentElement.getContentBackground()
                .setColor(AbstractMenu.BACKGROUND_COLOR);
        paymentElement.getCloseIcon()
                .registerEvent(MouseLeftClickEvent.class, event -> close());
        paymentElement.getCloseButton()
                .registerEvent(MouseLeftClickEvent.class, event -> close());
        paymentElement.setSuccess(this::proceedPurchase);

        confirmationElement.registerEvent(ConfirmEvent.class, event -> {
            if (!event.isConfirmed()) return;

            int finalPrice = NumberUtils.getDiscountedPrice(price, discount);
            if (playerBalance < finalPrice) {
                setLoading(false);
                confirmationElement.setEnabled(false);
                paymentElement.setEnabled(true);
            } else {
                proceedPurchase();
            }
        });

        root.addChild(confirmationElement, paymentElement);
    }

    public static CompletableFuture<RequestDonateProductPayload> requestProduct(String productId, int count) {
        return MessageService.get().sendAndAwait(
                "sim:req-don-prod",
                new RequestDonateProductPayload(productId, count),
                "sim:res-don-prod",
                RequestDonateProductPayload.class
        );
    }

    public static CompletableFuture<GetDonatePurchaseStatePayload> requestState(String productId) {
        return MessageService.get().sendAndAwait(
                GetDonatePurchaseStatePayload.REQUEST,
                new GetDonatePurchaseStatePayload(productId),
                GetDonatePurchaseStatePayload.RESPONSE,
                GetDonatePurchaseStatePayload.class
        );
    }

    private void proceedPurchase() {
        if (confirmOnly) {
            succeed();
            return;
        }

        MessageService.get().sendAndAwait(
                requestChannel,
                requestPaylodSupplier.get(),
                "sim:donate-buy-r",
                BuyDonateProductPayload.class
        ).whenComplete((response, throwable) -> {
            if (throwable != null) {
                closeInstant();
                ((AbstractMenu) getScreen()).raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
                LoggerUtils.error("Unexpected error while loading donate product", throwable);
                return;
            }

            String errorMessage = response.getErrorMessage();
            if (errorMessage != null && !errorMessage.isEmpty()) {
                closeInstant();
                ((AbstractMenu) getScreen()).raiseError(errorMessage);
                return;
            }

            succeed();
        });
    }

    private void succeed() {
        closeInstant();

        SoundPlayer.play(Sound.RANDOM_ORB);
        if (onSuccessPurchase != null) {
            onSuccessPurchase.run();
        }
    }

    public void setData(String displayName,
                        int price,
                        double discount,
                        int playerBalance,
                        Display display) {
        this.displayName = displayName == null ? null : TextUtil.getLocalizedText(displayName);
        this.price = price;
        this.discount = discount;
        this.playerBalance = playerBalance;

        paymentElement.setCost(NumberUtils.getDiscountedPrice(price, discount));
        paymentElement.setBalance(playerBalance);

        confirmationElement.setMessage(SimulatorI18n.of(
                SimulatorI18n.DONATE_CONFIRM_PURCHASE,
                displayName,
                NumberUtils.formatPrice(price, discount)
        ));
        confirmationElement.reset();

        setLoading(false);
        confirmationElement.setEnabled(true);
        paymentElement.setEnabled(false);
    }

    public CompletableFuture<RequestDonateProductPayload> load(String productId, int count) {
        return load(productId, count, false);
    }

    /**
     * Shows the product as {@link #load(String, int)} does, but confirming runs
     * {@link #onSuccessPurchase} without buying the product here. The caller has to charge for the
     * action it triggers, and it has to do so on its own terms rather than by trusting this modal.
     */
    public CompletableFuture<RequestDonateProductPayload> load(String productId, int count, boolean confirmOnly) {
        this.productId = productId;
        this.count = count;
        this.confirmOnly = confirmOnly;

        setLoading(true);
        confirmationElement.setEnabled(false);
        paymentElement.setEnabled(false);

        return requestProduct(productId, count)
                .whenComplete((response, throwable) -> {
                    if (!productId.equals(this.productId)) return;
                    if (count != this.count) return;

                    if (throwable != null) {
                        closeInstant();
                        ((AbstractMenu) getScreen()).raiseError(SimulatorI18n.of(SimulatorI18n.COMMON_UNEXPECTED_ERROR));
                        LoggerUtils.error("Unexpected error while loading donate product", throwable);
                        return;
                    }

                    if (response.getUnavailableReason() != null) {
                        closeInstant();
                        ((AbstractMenu) getScreen()).raiseError(response.getUnavailableReason());
                        return;
                    }

                    setData(
                            response.getDisplayName(),
                            response.getPrice(),
                            response.getDiscount(),
                            response.getPlayerBalance(),
                            response.getDisplay()
                    );
                });
    }

    public CompletableFuture<RequestDonateProductPayload> load(String productId) {
        return load(productId, 1);
    }

}
