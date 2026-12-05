package view.components;

import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A table model that shows a list of objects. Each column is described by a title and a
 * function that extracts the cell value from one object, so no table code is repeated.
 * Values keep their real type (numbers, dates), so clicking a column header sorts them correctly.
 */
public class ObjectTableModel<T> extends AbstractTableModel {
    private static final long serialVersionUID = 1L;

    private final List<String> names = new ArrayList<>();
    private final List<Function<T, Object>> getters = new ArrayList<>();
    private List<T> items = new ArrayList<>();

    public ObjectTableModel<T> column(String name, Function<T, Object> getter) {
        names.add(name);
        getters.add(getter);
        return this;
    }

    public void setItems(List<T> newItems) {
        this.items = new ArrayList<>(newItems);
        fireTableDataChanged();
    }

    public T getItem(int modelRow) {
        return items.get(modelRow);
    }

    public int size() {
        return items.size();
    }

    /** The object in the selected row of the table, or null when nothing is selected. */
    public T getSelected(JTable table) {
        int row = table.getSelectedRow();
        return row < 0 ? null : items.get(table.convertRowIndexToModel(row));
    }

    @Override
    public int getRowCount() {
        return items.size();
    }

    @Override
    public int getColumnCount() {
        return names.size();
    }

    @Override
    public String getColumnName(int column) {
        return names.get(column);
    }

    /** The class of the first value in the column, so numbers and dates sort as numbers and dates. */
    @Override
    public Class<?> getColumnClass(int column) {
        for (int row = 0; row < items.size(); row++) {
            Object v = getValueAt(row, column);
            if (v != null) {
                return v.getClass();
            }
        }
        return Object.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        return getters.get(column).apply(items.get(row));
    }
}