package vn.edu.hust.hotel.ui;

import java.awt.Component;
import java.util.function.Function;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.ListCellRenderer;

/**
 * Cách hiện các giá trị trong ô chọn.
 */
public final class UiRenderers {

    private UiRenderers() {
    }

    /** Hiện giá trị bằng tên hiển thị; giá trị null hiện bằng chữ đã cho. */
    public static <T> ListCellRenderer<Object> displayName(Function<T, String> name, String nullText) {
        return new DefaultListCellRenderer() {
            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                String text = value == null ? nullText : name.apply((T) value);
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        };
    }

    public static <T> ListCellRenderer<Object> displayName(Function<T, String> name) {
        return displayName(name, "");
    }
}
