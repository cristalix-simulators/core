package dev.matswuuu.simulator.game.booster.persistent;

import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.booster.BoosterItem;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class BoosterItemDocument extends GameObjectDocument<BoosterItem> {

    private BigNumberDocument quantity;

    @Override
    protected BoosterItem read() {
        return new BoosterItem();
    }

    @Override
    protected void write(BoosterItem object) {
        super.write(object);
        setQuantity(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(BoosterItem object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getQuantity()));
    }

}
