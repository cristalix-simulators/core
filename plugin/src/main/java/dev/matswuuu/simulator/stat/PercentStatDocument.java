package dev.matswuuu.simulator.stat;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PercentStatDocument extends StatDocument {

    private double value;

    public static PercentStatDocument from(PercentStat stat) {
        PercentStatDocument document = new PercentStatDocument();
        document.setName(stat.getName());
        document.setValue(readValue(stat));
        return document;
    }

    public static PercentStat to(PercentStatDocument document) {
        PercentStat stat = new PercentStat();
        stat.setName(document.getName());
        writeValue(stat, document.getValue());
        return stat;
    }

}
