package dev.matswuuu.simulator.game.aura.persistent;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class AuraDocument extends IdentifiableGameObjectDocument<Aura> {

    private Set<StatDocument<?>> stats;
    private boolean selected;
    private boolean locked;

    @Override
    protected void write(Aura object) {
        super.write(object);
        setStats(object.getStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
        setSelected(object.isSelected());
        setLocked(object.isLocked());
    }

    @Override
    protected Aura read() {
        return new Aura();
    }

    @Override
    protected void bind(Aura object) {
        object.setId(getId());
        object.setName(getName());
        object.setStats(getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
        object.setSelected(isSelected());
        object.setLocked(isLocked());
    }

}
