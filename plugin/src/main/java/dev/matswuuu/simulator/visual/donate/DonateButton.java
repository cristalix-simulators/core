package dev.matswuuu.simulator.visual.donate;

import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.RotatableWorldObject;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public class DonateButton extends WorldVisualObject implements RotatableWorldObject {

    private final DonateButtonData data;
    private ToDoubleFunction<VisualViewer> discountProvider = _ -> 0;
    private Predicate<VisualViewer> purchaseStateProvider = _ -> false;
    private Consumer<VisualViewer> onClick = _ -> {};

    public DonateButton(Location location) {
        this.data = new DonateButtonData();
        super(location);
        data.setId(getId());
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        DonateButtonData data = this.data.copy();
        data.setDiscount(discountProvider.applyAsDouble(visualViewer));
        data.setPurchased(purchaseStateProvider.test(visualViewer));
        return data;
    }

    @Override
    public void setLocation(Location location) {
        super.setLocation(location);
        data.setPos(MessageUtils.toArray(location));
    }

    @Override
    public void setRotation(double[] rotation) {
        data.setRotation(rotation);
    }

    public void setPrice(int price) {
        data.setPrice(price);
    }

    public void setSize(double[] size) {
        data.setSize(size);
    }

    @SuppressWarnings("unchecked")
    public <T extends VisualViewer> void setDiscountProvider(ToDoubleFunction<T> discountProvider) {
        this.discountProvider = visualViewer -> discountProvider.applyAsDouble((T) visualViewer);
    }

    @SuppressWarnings("unchecked")
    public <T extends VisualViewer> void setPurchaseStateProvider(Predicate<T> purchaseStateProvider) {
        this.purchaseStateProvider = visualViewer -> purchaseStateProvider.test((T) visualViewer);
    }

    @SuppressWarnings("unchecked")
    public <T extends VisualViewer> void setOnClick(Consumer<T> onClick) {
        this.onClick = visualViewer -> onClick.accept((T) visualViewer);
    }

    public void click(VisualViewer visualViewer) {
        onClick.accept(visualViewer);
    }

}
