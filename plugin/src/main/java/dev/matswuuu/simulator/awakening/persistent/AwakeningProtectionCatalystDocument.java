package dev.matswuuu.simulator.awakening.persistent;

import dev.matswuuu.simulator.awakening.AwakeningProtectionCatalyst;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AwakeningProtectionCatalystDocument extends GameObjectDocument<AwakeningProtectionCatalyst> {

    private BigNumberDocument quantity;

    @Override
    protected AwakeningProtectionCatalyst read() {
        return new AwakeningProtectionCatalyst();
    }

    @Override
    protected void write(AwakeningProtectionCatalyst object) {
        super.write(object);
        setQuantity(BigNumberDocument.from(object.getQuantity()));
    }

    @Override
    protected void bind(AwakeningProtectionCatalyst object) {
        object.setName(getName());
        object.setQuantity(BigNumberDocument.to(getQuantity()));
    }

}
