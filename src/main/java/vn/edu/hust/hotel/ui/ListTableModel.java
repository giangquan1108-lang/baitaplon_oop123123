package vn.edu.hust.hotel.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

/**
 * Bảng chỉ đọc hiển thị một danh sách đối tượng, mỗi cột lấy giá trị bằng một hàm.
 *
 * @param <T> kiểu đối tượng của mỗi dòng
 */
public class ListTableModel<T> extends AbstractTableModel {

    /** Một cột: tiêu đề và cách lấy giá trị từ đối tượng. */
    public record Column<T>(String title, Function<T, ?> value) {
    }

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    public ListTableModel(List<Column<T>> columns) {
        this.columns = List.copyOf(columns);
    }

    public static <T> Column<T> column(String title, Function<T, ?> value) {
        return new Column<>(title, value);
    }

    public void setRows(List<T> rows) {
        this.rows = new ArrayList<>(rows);
        fireTableDataChanged();
    }

    public List<T> getRows() {
        return List.copyOf(rows);
    }

    public T getRow(int index) {
        return rows.get(index);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).title();
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Object value = columns.get(columnIndex).value().apply(rows.get(rowIndex));
        return value == null ? "" : value;
    }
}
