package dev.matswuuu.simulator.stat;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class FlatStatDocument extends StatDocument {

    private double value;

    public static FlatStatDocument from(FlatStat stat) {
        FlatStatDocument document = new FlatStatDocument();
        document.setName(stat.getName());
        document.setValue(readValue(stat));
        return document;
    }

    public static FlatStat to(FlatStatDocument document) {
        FlatStat stat = new FlatStat();
        stat.setName(document.getName());
        writeValue(stat, document.getValue());
        return stat;
    }

}
