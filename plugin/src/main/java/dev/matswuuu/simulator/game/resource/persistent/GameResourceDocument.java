package dev.matswuuu.simulator.game.resource.persistent;

import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class GameResourceDocument extends GameObjectDocument<GameResource> {

    private BigNumberDocument value;

    @Override
    protected GameResource read() {
        return new GameResource();
    }

    @Override
    protected void write(GameResource object) {
        super.write(object);
        setValue(BigNumberDocument.from(object.getValue()));
    }

    @Override
    protected void bind(GameResource object) {
        object.setName(getName());
        object.setValue(BigNumberDocument.to(getValue()));
    }

}
