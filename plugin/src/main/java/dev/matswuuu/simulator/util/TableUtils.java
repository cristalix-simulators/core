package dev.matswuuu.simulator.util;

import com.google.common.collect.Table;
import lombok.experimental.UtilityClass;

import java.util.HashSet;
import java.util.Set;

@UtilityClass
public class TableUtils {

    public <R, C, V> void setAdd(Table<R, C, Set<V>> table,
                                 R row, C col, V value) {
        Set<V> values = table.get(row, col);
        if (values == null) {
            values = new HashSet<>();
            table.put(row, col, values);
        }
        values.add(value);
    }

    public <R, C, V> void setRemove(Table<R, C, Set<V>> table,
                                    R row, C col, V value) {
        Set<V> values = table.get(row, col);
        if (values != null) {
            values.remove(value);
            if (values.isEmpty()) {
                table.remove(row, col);
            }
        }
    }

}
