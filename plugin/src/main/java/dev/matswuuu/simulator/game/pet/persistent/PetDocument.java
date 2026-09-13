package dev.matswuuu.simulator.game.pet.persistent;

import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.stat.persistent.StatDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Set;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class PetDocument extends IdentifiableGameObjectDocument<Pet> {

    private Set<StatDocument<?>> stats;
    private boolean selected;
    private boolean locked;
    private int awakeningTimes;

    @Override
    protected void write(Pet object) {
        super.write(object);
        setStats(object.getStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
        setSelected(object.isSelected());
        setLocked(object.isLocked());
        setAwakeningTimes(object.getAwakeningTimes());
    }

    @Override
    protected Pet read() {
        return new Pet();
    }

    @Override
    protected void bind(Pet object) {
        object.setId(getId());
        object.setName(getName());
        object.setStats(getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
        object.setSelected(isSelected());
        object.setLocked(isLocked());
        object.setAwakeningTimes(getAwakeningTimes());
    }

}
