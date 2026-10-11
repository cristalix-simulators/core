package dev.matswuuu.simulator.util;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import lombok.experimental.UtilityClass;

import java.util.*;
import java.util.function.Supplier;

@UtilityClass
public class TableUtils {

    public <R, C, V, T extends Collection<V>> void collectionAdd(Table<R, C, T> table,
                                                                 Supplier<T> factory,
                                                                 R row, C col, V value) {
        T values = table.get(row, col);
        if (values == null) {
            values = factory.get();
            table.put(row, col, values);
        }
        values.add(value);
    }

    public <R, C, V, T extends Collection<V>> void collectionRemove(Table<R, C, T> table,
                                                                    R row, C col, V value) {
        T values = table.get(row, col);
        if (values != null) {
            values.remove(value);
            if (values.isEmpty()) {
                table.remove(row, col);
            }
        }
    }

    public <R, C, V> void listAdd(Table<R, C, List<V>> table,
                                  R row, C col, V value) {
        collectionAdd(table, ArrayList::new, row, col, value);
    }

    public <R, C, V> void setAdd(Table<R, C, Set<V>> table,
                                  R row, C col, V value) {
        collectionAdd(table, HashSet::new, row, col, value);
    }

    public <R, C, V> Map<R, Map<C, V>> toMap(Table<R, C, V> table) {
        Map<R, Map<C, V>> map = new HashMap<>();
        table.rowMap().forEach((row, columns) -> map.put(row, new HashMap<>(columns)));
        return map;
    }

    public <R, C, V> Table<R, C, V> toTable(Map<R, Map<C, V>> map) {
        Table<R, C, V> table = HashBasedTable.create();
        if (map != null) {
            map.forEach((row, columns) -> {
                if (columns != null) {
                    columns.forEach((column, value) -> table.put(row, column, value));
                }
            });
        }
        return table;
    }

}
