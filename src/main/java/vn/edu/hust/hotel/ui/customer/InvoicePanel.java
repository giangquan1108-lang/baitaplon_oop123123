package vn.edu.hust.hotel.ui.customer;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.InvoiceLine;
import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.ui.FormPanel;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiRenderers;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC10 – Hóa đơn lập khi trả phòng (xem chi tiết, giảm giá), UC11 – Thanh toán.
 */
public class InvoicePanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Map<String, String> guestNames = new HashMap<>();
    final JCheckBox unpaidOnly = new JCheckBox("Chỉ hóa đơn chưa thanh toán", true);
    final TablePanel<Invoice> table = new TablePanel<>(List.of(
            column("Mã hóa đơn", Invoice::getId),
            column("Đặt phòng", Invoice::getReservationId),
            column("Khách", (Invoice i) -> guestNames.getOrDefault(i.getGuestId(), i.getGuestId())),
            column("Phòng", Invoice::getRoomNumber),
            column("Ngày lập", (Invoice i) -> UiUtils.formatDateTime(i.getCreatedAt())),
            column("Tổng cộng", (Invoice i) -> UiUtils.formatMoney(i.getTotal())),
            column("Trạng thái", (Invoice i) -> i.getStatus().getDisplayName())));
    final JTextArea detail = new JTextArea(18, 44);
    final JTextField discountField = new JTextField(12);
    final JComboBox<PaymentMethod> methodBox = new JComboBox<>(PaymentMethod.values());
    final JTextField receivedField = new JTextField(12);

    public InvoicePanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        unpaidOnly.addActionListener(e -> refresh());
        detail.setEditable(false);
        detail.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        methodBox.setRenderer(UiRenderers.displayName(PaymentMethod::getDisplayName));

        JButton discount = new JButton("Áp dụng giảm giá");
        discount.addActionListener(e -> applyDiscount());
        JButton pay = new JButton("Thanh toán");
        pay.addActionListener(e -> pay());
        FormPanel actions = new FormPanel("Giảm giá và thanh toán")
                .addRow("Giảm giá", discountField)
                .addButtons(discount)
                .addRow("Hình thức", methodBox)
                .addRow("Khách đưa", receivedField)
                .addButtons(pay);

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.add(new JScrollPane(detail), BorderLayout.CENTER);
        right.add(actions, BorderLayout.SOUTH);

        JPanel left = new JPanel(new BorderLayout(4, 4));
        left.add(unpaidOnly, BorderLayout.NORTH);
        left.add(table, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.55);
        table.onSelectionChanged(this::showInvoice);
        add(split, BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> {
            guestNames.clear();
            for (Guest guest : context.getGuests().listAll()) {
                guestNames.put(guest.getId(), guest.getFullName());
            }
            List<Invoice> invoices = unpaidOnly.isSelected()
                    ? context.getInvoices().listUnpaid()
                    : context.getInvoices().listAll();
            String selectedId = table.getSelected().map(Invoice::getId).orElse(null);
            table.setRows(invoices.stream().sorted(Comparator.comparing(Invoice::getCreatedAt).reversed()).toList());
            if (selectedId != null) {
                table.selectFirst(i -> i.getId().equals(selectedId));
            } else if (!table.getRows().isEmpty()) {
                table.select(table.getRows().get(0));
            }
            showInvoice(table.getSelected());
        });
    }

    private void showInvoice(Optional<Invoice> selected) {
        if (selected.isEmpty()) {
            detail.setText("Chọn một hóa đơn để xem chi tiết.");
            discountField.setText("");
            receivedField.setText("");
            return;
        }
        Invoice invoice = selected.get();
        detail.setText(describe(invoice));
        detail.setCaretPosition(0);
        discountField.setText(UiUtils.formatMoney(invoice.getDiscount()));
        receivedField.setText(UiUtils.formatMoney(invoice.getTotal()));
    }

    /** Nội dung hóa đơn dạng văn bản để xem và in. */
    String describe(Invoice i) {
        StringBuilder sb = new StringBuilder();
        sb.append("HÓA ĐƠN ").append(i.getId()).append('\n');
        sb.append("Khách: ").append(guestNames.getOrDefault(i.getGuestId(), i.getGuestId())).append('\n');
        sb.append("Phòng ").append(i.getRoomNumber()).append(", đặt phòng ").append(i.getReservationId()).append('\n');
        sb.append("Lưu trú: ").append(UiUtils.formatDate(i.getCheckInDate())).append(" → ")
                .append(UiUtils.formatDate(i.getCheckOutDate())).append('\n');
        sb.append("Lập lúc: ").append(UiUtils.formatDateTime(i.getCreatedAt())).append('\n');
        sb.append("-".repeat(44)).append('\n');
        line(sb, "Tiền phòng", i.getRoomCharge());
        for (InvoiceLine l : i.getServiceLines()) {
            line(sb, l.description() + " x" + l.quantity(), l.amount());
        }
        sb.append("-".repeat(44)).append('\n');
        line(sb, "Cộng", i.getSubtotal());
        line(sb, "Giảm giá", -i.getDiscount());
        line(sb, "Thuế " + Math.round(i.getTaxRate() * 100) + "%", i.getTax());
        line(sb, "TỔNG CỘNG", i.getTotal());
        sb.append("-".repeat(44)).append('\n');
        sb.append("Trạng thái: ").append(i.getStatus().getDisplayName()).append('\n');
        context.getPayments().findByInvoice(i.getId()).ifPresent(p -> {
            sb.append("Thanh toán: ").append(p.method().getDisplayName()).append(" lúc ")
                    .append(UiUtils.formatDateTime(p.paidAt())).append('\n');
            sb.append("Khách đưa: ").append(UiUtils.formatMoney(p.amountReceived()))
                    .append(", tiền thối: ").append(UiUtils.formatMoney(p.change())).append('\n');
        });
        return sb.toString();
    }

    private static void line(StringBuilder sb, String label, long amount) {
        String money = UiUtils.formatMoney(amount);
        String name = label.length() > 28 ? label.substring(0, 27) + "…" : label;
        sb.append(name).append(" ".repeat(Math.max(1, 44 - name.length() - money.length()))).append(money)
                .append('\n');
    }

    private Invoice requireSelected() {
        return table.getSelected().orElseThrow(() -> new ValidationException("Hãy chọn một hóa đơn trong bảng"));
    }

    void applyDiscount() {
        UiUtils.run(this, () -> {
            Invoice invoice = requireSelected();
            context.getInvoices().applyDiscount(invoice.getId(), UiUtils.parseMoney(discountField.getText(), "Giảm giá"));
            refresh();
        });
    }

    void pay() {
        UiUtils.run(this, () -> {
            Invoice invoice = requireSelected();
            PaymentMethod method = (PaymentMethod) methodBox.getSelectedItem();
            long received = UiUtils.parseMoney(receivedField.getText(), "Số tiền khách đưa");
            if (!UiUtils.confirm(this, "Thu " + UiUtils.formatMoney(invoice.getTotal()) + " cho hóa đơn "
                    + invoice.getId() + " bằng " + method.getDisplayName().toLowerCase() + "?")) {
                return;
            }
            Payment payment = context.getPayments().pay(invoice.getId(), method, received);
            refresh();
            UiUtils.showInfo(this, "Đã thanh toán hóa đơn " + invoice.getId() + ".\nTiền thối lại khách: "
                    + UiUtils.formatMoney(payment.change()));
        });
    }
}
