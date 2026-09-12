package dev.matswuuu.simulator.game.booster.persistent;

import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public abstract class BoosterItemDocument<T extends BoosterItem> extends GameObjectDocument<T> {

    private BigNumberDocument quantity;

    @Override
    protected void write(T object) {
        super.write(object);
        setQuantity(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(T object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getQuantity()));
    }

}
