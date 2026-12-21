package vn.edu.hust.hotel.ui.customer;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.ui.FormPanel;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiRenderers;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC09 – Quản lý danh mục và giá dịch vụ.
 */
public class ServiceCatalogPanel extends JPanel implements Refreshable {

    private final AppContext context;
    final TablePanel<ServiceItem> table = new TablePanel<>(List.of(
            column("Mã", ServiceItem::getCode),
            column("Tên dịch vụ", ServiceItem::getName),
            column("Nhóm", (ServiceItem s) -> s.getCategory().getDisplayName()),
            column("Đơn giá", (ServiceItem s) -> UiUtils.formatMoney(s.getUnitPrice())),
            column("Trạng thái", (ServiceItem s) -> s.isActive() ? "Đang cung cấp" : "Ngừng cung cấp")));
    final JTextField codeField = new JTextField(10);
    final JTextField nameField = new JTextField(20);
    final JComboBox<ServiceCategory> categoryBox = new JComboBox<>(ServiceCategory.values());
    final JTextField priceField = new JTextField(12);

    public ServiceCatalogPanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        categoryBox.setRenderer(UiRenderers.displayName(ServiceCategory::getDisplayName));
        JButton add = new JButton("Thêm dịch vụ");
        JButton update = new JButton("Cập nhật");
        JButton discontinue = new JButton("Ngừng cung cấp");
        JButton reactivate = new JButton("Cung cấp lại");
        add.addActionListener(e -> addService());
        update.addActionListener(e -> updateService());
        discontinue.addActionListener(e -> discontinueService());
        reactivate.addActionListener(e -> reactivateService());
        FormPanel form = new FormPanel("Thông tin dịch vụ")
                .addRow("Mã", codeField)
                .addRow("Tên dịch vụ", nameField)
                .addRow("Nhóm", categoryBox)
                .addRow("Đơn giá", priceField)
                .addButtons(add, update)
                .addButtons(discontinue, reactivate);
        JPanel side = new JPanel(new BorderLayout());
        side.add(form, BorderLayout.NORTH);

        table.onSelectionChanged(this::showService);
        add(table, BorderLayout.CENTER);
        add(side, BorderLayout.EAST);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> table.setRows(context.getCatalog().listAll()));
    }

    private void showService(Optional<ServiceItem> selected) {
        selected.ifPresent(s -> {
            codeField.setText(s.getCode());
            nameField.setText(s.getName());
            categoryBox.setSelectedItem(s.getCategory());
            priceField.setText(UiUtils.formatMoney(s.getUnitPrice()));
        });
    }

    void addService() {
        UiUtils.run(this, () -> {
            ServiceItem item = context.getCatalog().addService(codeField.getText(), nameField.getText(),
                    (ServiceCategory) categoryBox.getSelectedItem(), UiUtils.parseMoney(priceField.getText(), "Đơn giá"));
            afterChange(item);
            UiUtils.showInfo(this, "Đã thêm dịch vụ " + item.getCode() + " – " + item.getName());
        });
    }

    void updateService() {
        UiUtils.run(this, () -> afterChange(context.getCatalog().updateService(codeField.getText(),
                nameField.getText(), (ServiceCategory) categoryBox.getSelectedItem(),
                UiUtils.parseMoney(priceField.getText(), "Đơn giá"))));
    }

    void discontinueService() {
        UiUtils.run(this, () -> afterChange(context.getCatalog().discontinue(codeField.getText())));
    }

    void reactivateService() {
        UiUtils.run(this, () -> afterChange(context.getCatalog().reactivate(codeField.getText())));
    }

    private void afterChange(ServiceItem item) {
        refresh();
        table.selectFirst(s -> s.getCode().equals(item.getCode()));
    }
}
