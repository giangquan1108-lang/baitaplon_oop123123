package vn.edu.hust.hotel.ui;

import java.awt.BorderLayout;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;

/**
 * Một bảng có thanh cuộn, chọn một dòng mỗi lần.
 *
 * @param <T> kiểu đối tượng của mỗi dòng
 */
public class TablePanel<T> extends JPanel {

    private final ListTableModel<T> model;
    private final JTable table;

    public TablePanel(List<ListTableModel.Column<T>> columns) {
        super(new BorderLayout());
        model = new ListTableModel<>(columns);
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setRowHeight(22);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    /** Thay toàn bộ dữ liệu, giữ lại dòng đang chọn nếu nó vẫn còn. */
    public void setRows(List<T> rows) {
        Optional<T> previous = getSelected();
        model.setRows(rows);
        previous.ifPresent(this::select);
    }

    public List<T> getRows() {
        return model.getRows();
    }

    public Optional<T> getSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return Optional.empty();
        }
        return Optional.of(model.getRow(table.convertRowIndexToModel(viewRow)));
    }

    /** Chọn dòng chứa đối tượng bằng (equals) đối tượng đã cho. */
    public void select(T item) {
        selectFirst(item::equals);
    }

    /** Chọn dòng đầu tiên thỏa điều kiện; không có dòng nào thì bỏ chọn. */
    public void selectFirst(Predicate<T> condition) {
        List<T> rows = model.getRows();
        for (int i = 0; i < rows.size(); i++) {
            if (condition.test(rows.get(i))) {
                int viewRow = table.convertRowIndexToView(i);
                table.getSelectionModel().setSelectionInterval(viewRow, viewRow);
                return;
            }
        }
        table.clearSelection();
    }

    public void onSelectionChanged(Consumer<Optional<T>> listener) {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                listener.accept(getSelected());
            }
        });
    }

    public JTable getTable() {
        return table;
    }
}
