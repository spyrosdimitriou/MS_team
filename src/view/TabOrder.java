package view;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JTable;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.FocusTraversalPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The order of the Tab key in the main window. MainFrame gives the order (first the fields, list and buttons
 * of the screen on show, then the menu on the left) and Tab goes round it: after the last one it starts again
 * at the first, so it always starts and ends at the same place. Shift+Tab goes the other way.
 */
public class TabOrder extends FocusTraversalPolicy {
    private final Supplier<List<Component>> order;

    public TabOrder(Supplier<List<Component>> order) {
        this.order = order;
    }

    /** The components of the order that can take the focus right now (shown and enabled). */
    private List<Component> usable() {
        List<Component> list = new ArrayList<>();
        for (Component c : order.get()) {
            if (c.isShowing() && c.isEnabled() && c.isFocusable()) {
                list.add(c);
            }
        }
        return list;
    }

    /** Position of c in the list; a component inside a listed one (e.g. a part of a drop-down) counts as it. */
    private static int indexOf(List<Component> list, Component c) {
        for (Component k = c; k != null; k = k.getParent()) {
            int i = list.indexOf(k);
            if (i >= 0) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public Component getComponentAfter(Container root, Component current) {
        List<Component> list = usable();
        return list.isEmpty() ? null : list.get((indexOf(list, current) + 1) % list.size());
    }

    @Override
    public Component getComponentBefore(Container root, Component current) {
        List<Component> list = usable();
        if (list.isEmpty()) {
            return null;
        }
        int i = indexOf(list, current);
        return list.get(i <= 0 ? list.size() - 1 : i - 1);
    }

    @Override
    public Component getFirstComponent(Container root) {
        List<Component> list = usable();
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Component getLastComponent(Container root) {
        List<Component> list = usable();
        return list.isEmpty() ? null : list.get(list.size() - 1);
    }

    @Override
    public Component getDefaultComponent(Container root) {
        return getFirstComponent(root);
    }

    /**
     * Adds to "out", in screen order, everything inside c that the user can Tab to: buttons, check boxes,
     * text fields, drop-downs, tables and panels marked with Theme.TAB_STOP (dashboard cards and rows, the
     * calendar month). It does not look inside those (a drop-down has its own small button).
     */
    public static void collect(Component c, List<Component> out) {
        if (!c.isVisible() || c instanceof JScrollBar) {
            return;
        }
        if (c instanceof AbstractButton || c instanceof JComboBox || c instanceof JTable
                || (c instanceof JTextComponent && ((JTextComponent) c).isEditable())
                || (c instanceof JComponent && Boolean.TRUE.equals(((JComponent) c).getClientProperty(Theme.TAB_STOP)))) {
            out.add(c);
            return;
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                collect(child, out);
            }
        }
    }
}
