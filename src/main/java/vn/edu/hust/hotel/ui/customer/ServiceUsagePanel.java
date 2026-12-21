package vn.edu.hust.hotel.ui.customer;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.model.ServiceUsage;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiRenderers;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC08 – Ghi nhận dịch vụ khách gọi trong thời gian lưu trú.
 */
public class ServiceUsagePanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Map<String, String> guestNames = new HashMap<>();
    final JComboBox<Reservation> stayBox = new JComboBox<>();
    final JComboBox<ServiceItem> serviceBox = new JComboBox<>();
    final JTextField quantityField = new JTextField("1", 4);
    final TablePanel<ServiceUsage> table = new TablePanel<>(List.of(
            column("Thời điểm", (ServiceUsage u) -> UiUtils.formatDateTime(u.usedAt())),
            column("Mã", ServiceUsage::serviceCode),
            column("Dịch vụ", ServiceUsage::serviceName),
            column("Đơn giá", (ServiceUsage u) -> UiUtils.formatMoney(u.unitPrice())),
            column("Số lượng", ServiceUsage::quantity),
            column("Thành tiền", (ServiceUsage u) -> UiUtils.formatMoney(u.amount()))));
    final JLabel totalLabel = new JLabel(" ");

    public ServiceUsagePanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        stayBox.setRenderer(UiRenderers.displayName((Reservation r) -> "Phòng " + r.getRoomNumber() + " – "
                + guestNames.getOrDefault(r.getGuestId(), r.getGuestId()) + " (" + r.getId() + ")",
                "— chọn khách đang ở —"));
        serviceBox.setRenderer(UiRenderers.displayName((ServiceItem s) -> s.getCode() + " – " + s.getName() + " – "
                + UiUtils.formatMoney(s.getUnitPrice()), "— chọn dịch vụ —"));
        stayBox.addActionListener(e -> showUsages());

        JButton record = new JButton("Ghi nhận");
        record.addActionListener(e -> recordUsage());
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bar.setBorder(BorderFactory.createTitledBorder("Ghi dịch vụ cho khách đang ở"));
        bar.add(new JLabel("Lượt lưu trú"));
        bar.add(stayBox);
        bar.add(new JLabel("Dịch vụ"));
        bar.add(serviceBox);
        bar.add(new JLabel("Số lượng"));
        bar.add(quantityField);
        bar.add(record);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(totalLabel);

        add(bar, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> {
            guestNames.clear();
            for (Guest guest : context.getGuests().listAll()) {
                guestNames.put(guest.getId(), guest.getFullName());
            }
            String stayId = stayBox.getSelectedItem() instanceof Reservation r ? r.getId() : null;
            String code = serviceBox.getSelectedItem() instanceof ServiceItem s ? s.getCode() : null;
            stayBox.removeAllItems();
            stayBox.addItem(null);
            for (Reservation r : context.getStays().listCurrentStays()) {
                stayBox.addItem(r);
                if (r.getId().equals(stayId)) {
                    stayBox.setSelectedItem(r);
                }
            }
            serviceBox.removeAllItems();
            serviceBox.addItem(null);
            for (ServiceItem item : context.getCatalog().listActive()) {
                serviceBox.addItem(item);
                if (item.getCode().equals(code)) {
                    serviceBox.setSelectedItem(item);
                }
            }
            showUsages();
        });
    }

    private void showUsages() {
        if (stayBox.getSelectedItem() instanceof Reservation r) {
            UiUtils.run(this, () -> {
                table.setRows(context.getUsages().listByReservation(r.getId()));
                totalLabel.setText("Tổng tiền dịch vụ của lượt này: "
                        + UiUtils.formatMoney(context.getUsages().totalForReservation(r.getId())));
            });
        } else {
            table.setRows(List.of());
            totalLabel.setText(" ");
        }
    }

    void recordUsage() {
        UiUtils.run(this, () -> {
            if (!(stayBox.getSelectedItem() instanceof Reservation stay)) {
                throw new ValidationException("Hãy chọn lượt lưu trú của khách đang ở");
            }
            if (!(serviceBox.getSelectedItem() instanceof ServiceItem item)) {
                throw new ValidationException("Hãy chọn dịch vụ khách gọi");
            }
            int quantity = UiUtils.parsePositiveInt(quantityField.getText(), "Số lượng");
            context.getUsages().recordUsage(stay.getId(), item.getCode(), quantity);
            quantityField.setText("1");
            showUsages();
        });
    }
}
