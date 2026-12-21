package vn.edu.hust.hotel.ui.customer;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.ui.FormPanel;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC07 – Quản lý hồ sơ khách: tìm, thêm, sửa.
 */
public class GuestPanel extends JPanel implements Refreshable {

    private final AppContext context;
    final JTextField searchField = new JTextField(20);
    final TablePanel<Guest> table = new TablePanel<>(List.of(
            column("Mã", Guest::getId),
            column("Họ tên", Guest::getFullName),
            column("Số giấy tờ", Guest::getIdNumber),
            column("Điện thoại", Guest::getPhone),
            column("Email", Guest::getEmail),
            column("Quốc tịch", Guest::getNationality)));
    final JTextField nameField = new JTextField(20);
    final JTextField idNumberField = new JTextField(20);
    final JTextField phoneField = new JTextField(20);
    final JTextField emailField = new JTextField(20);
    final JTextField nationalityField = new JTextField("Việt Nam", 20);
    private String editingId;

    public GuestPanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton searchButton = new JButton("Tìm");
        searchButton.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        searchBar.add(new JLabel("Tên, số điện thoại hoặc số giấy tờ"));
        searchBar.add(searchField);
        searchBar.add(searchButton);

        JButton add = new JButton("Thêm khách");
        JButton update = new JButton("Lưu thay đổi");
        JButton clear = new JButton("Nhập mới");
        add.addActionListener(e -> addGuest());
        update.addActionListener(e -> updateGuest());
        clear.addActionListener(e -> clearForm());
        FormPanel form = new FormPanel("Hồ sơ khách")
                .addRow("Họ tên *", nameField)
                .addRow("CCCD / hộ chiếu *", idNumberField)
                .addRow("Điện thoại", phoneField)
                .addRow("Email", emailField)
                .addRow("Quốc tịch", nationalityField)
                .addButtons(add, update, clear);
        JPanel side = new JPanel(new BorderLayout());
        side.add(form, BorderLayout.NORTH);

        table.onSelectionChanged(this::showGuest);
        add(searchBar, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        add(side, BorderLayout.EAST);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> table.setRows(context.getGuests().search(searchField.getText())));
    }

    private void showGuest(Optional<Guest> selected) {
        selected.ifPresent(g -> {
            editingId = g.getId();
            nameField.setText(g.getFullName());
            idNumberField.setText(g.getIdNumber());
            phoneField.setText(g.getPhone());
            emailField.setText(g.getEmail());
            nationalityField.setText(g.getNationality());
        });
    }

    void addGuest() {
        UiUtils.run(this, () -> {
            Guest guest = context.getGuests().addGuest(nameField.getText(), idNumberField.getText(),
                    phoneField.getText(), emailField.getText(), nationalityField.getText());
            searchField.setText("");
            refresh();
            table.selectFirst(g -> g.getId().equals(guest.getId()));
            UiUtils.showInfo(this, "Đã thêm khách " + guest);
        });
    }

    void updateGuest() {
        UiUtils.run(this, () -> {
            if (editingId == null) {
                throw new ValidationException("Hãy chọn khách cần sửa trong bảng");
            }
            Guest guest = context.getGuests().updateGuest(editingId, nameField.getText(), idNumberField.getText(),
                    phoneField.getText(), emailField.getText(), nationalityField.getText());
            refresh();
            table.selectFirst(g -> g.getId().equals(guest.getId()));
            UiUtils.showInfo(this, "Đã lưu hồ sơ " + guest);
        });
    }

    private void clearForm() {
        table.getTable().clearSelection();
        editingId = null;
        nameField.setText("");
        idNumberField.setText("");
        phoneField.setText("");
        emailField.setText("");
        nationalityField.setText("Việt Nam");
    }
}
