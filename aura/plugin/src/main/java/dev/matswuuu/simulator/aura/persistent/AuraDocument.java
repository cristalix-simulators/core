package dev.matswuuu.simulator.aura.persistent;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.stat.StatDocument;
import lombok.Data;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
public class AuraDocument {

    private UUID id;
    private String name;
    private Set<StatDocument> stats;
    private boolean selected;
    private boolean locked;

    public static AuraDocument from(Aura aura) {
        AuraDocument document = new AuraDocument();
        document.setId(aura.getId());
        document.setName(aura.getName());
        document.setStats(aura.getStats().stream()
                .map(StatDocument::from)
                .collect(Collectors.toSet()));
//        document.setSelected(aura.isSelected());
        document.setLocked(aura.isLocked());
        return document;
    }

    public static Aura to(AuraDocument document) {
        Aura aura = new Aura();
        aura.setId(document.getId());
        aura.setName(document.getName());
        aura.setStats(document.getStats().stream()
                .map(StatDocument::to)
                .collect(Collectors.toSet()));
//        aura.setSelected(document.isSelected());
        aura.setLocked(document.isLocked());
        return aura;
    }

}
