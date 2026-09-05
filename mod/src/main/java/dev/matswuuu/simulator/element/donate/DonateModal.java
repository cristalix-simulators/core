package dev.matswuuu.simulator.element.donate;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.donate.payload.BuyDonateProductPayload;
import dev.matswuuu.simulator.donate.payload.RequestDonateProductPayload;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.util.NumberUtils;
import dev.matswuuu.simulator.visual.display.Display;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.Payment;
import gg.cristalix.enginex.element.screen.type.GuiModal;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.Sound;
import gg.cristalix.enginex.sound.SoundPlayer;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Setter
public class DonateModal extends GuiModal {

    private final Text loadingElement;
    private final CompoundDisplay compoundDisplay;
    private final ConfirmationElement confirmationElement;
    private final Payment paymentElement;

    private String productId;
    private int count;
    private String requestChannel = "sim:donate-buy";
    private Supplier<Object> requestPaylodSupplier = () -> new BuyDonateProductPayload(productId, count);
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
        this.loadingElement = new Text("\uF03A")
                .setOriginAndAlign(Relative.CENTER)
                .setScale(new V3(4, 4));

        this.compoundDisplay = new CompoundDisplay();
        this.confirmationElement = new ConfirmationElement();
        confirmationElement.addChild(0, compoundDisplay);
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
                loadingElement.setEnabled(false);
                confirmationElement.setEnabled(false);
                paymentElement.setEnabled(true);
            } else {
                proceedPurchase();
            }
        });

        addChild(loadingElement, confirmationElement, paymentElement);
        setCloseOnEsc(true);
    }

    public static CompletableFuture<RequestDonateProductPayload> requestProduct(String productId, int count) {
        return MessageService.get().sendAndAwait(
                "sim:req-don-prod",
                new RequestDonateProductPayload(productId, count),
                "sim:res-don-prod",
                RequestDonateProductPayload.class
        );
    }

    private void proceedPurchase() {
        MessageService.get().sendAndAwait(
                requestChannel,
                requestPaylodSupplier.get(),
                "sim:donate-buy-r",
                BuyDonateProductPayload.class
        ).whenComplete((response, throwable) -> {
            closeInstant();

            if (throwable != null) {
                ((AbstractMenu) getScreen()).raiseError("§cПроизошла непредвиденная ошибка");
                LoggerUtils.error("Unexpected error while loading donate product", throwable);
                return;
            }

            String errorMessage = response.getErrorMessage();
            if (errorMessage != null && !errorMessage.isEmpty()) {
                ((AbstractMenu) getScreen()).raiseError("§c" + errorMessage);
                return;
            }

            SoundPlayer.play(Sound.RANDOM_ORB);
            if (onSuccessPurchase != null) {
                onSuccessPurchase.run();
            }
        });
    }

    public void setData(String displayName,
                        int price,
                        double discount,
                        int playerBalance,
                        Display display) {
        this.displayName = displayName;
        this.price = price;
        this.discount = discount;
        this.playerBalance = playerBalance;

        paymentElement.setCost(NumberUtils.getDiscountedPrice(price, discount));
        paymentElement.setBalance(playerBalance);

        confirmationElement.setMessage(String.format(
                "Вы уверены, что хотите купить §a«%s»§r за %s?",
                displayName,
                NumberUtils.formatPrice(price, discount)
        ));
        confirmationElement.reset();
        compoundDisplay.setSize(new V3(confirmationElement.getScaledSizeX(), confirmationElement.getScaledSizeX()))
                .setEnabled(display != null)
                .apply(display);

        loadingElement.setEnabled(false);
        confirmationElement.setEnabled(true);
        paymentElement.setEnabled(false);
    }

    public CompletableFuture<RequestDonateProductPayload> load(String productId, int count) {
        this.productId = productId;
        this.count = count;

        loadingElement.setEnabled(true);
        confirmationElement.setEnabled(false);
        paymentElement.setEnabled(false);

        return requestProduct(productId, count)
                .whenComplete((response, throwable) -> {
                    if (!productId.equals(this.productId)) return;
                    if (count != this.count) return;

                    if (throwable != null) {
                        closeInstant();
                        ((AbstractMenu) getScreen()).raiseError("§cПроизошла непредвиденная ошибка");
                        LoggerUtils.error("Unexpected error while loading donate product", throwable);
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
