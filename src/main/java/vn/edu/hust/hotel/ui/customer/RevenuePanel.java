package vn.edu.hust.hotel.ui.customer;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.model.RevenueReport;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC12 – Thống kê doanh thu theo khoảng ngày thanh toán.
 */
public class RevenuePanel extends JPanel implements Refreshable {

    private final AppContext context;
    final JTextField fromField = new JTextField(9);
    final JTextField toField = new JTextField(9);
    final JLabel invoiceCount = value();
    final JLabel roomRevenue = value();
    final JLabel serviceRevenue = value();
    final JLabel discount = value();
    final JLabel tax = value();
    final JLabel total = value();
    RevenueReport lastReport;

    public RevenuePanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        LocalDate today = LocalDate.now(context.getClock());
        fromField.setText(UiUtils.formatDate(today.withDayOfMonth(1)));
        toField.setText(UiUtils.formatDate(today));
        JButton show = new JButton("Xem thống kê");
        show.addActionListener(e -> showReport());
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bar.setBorder(BorderFactory.createTitledBorder("Khoảng ngày thanh toán (dd/MM/yyyy, tính cả hai đầu)"));
        bar.add(new JLabel("Từ ngày"));
        bar.add(fromField);
        bar.add(new JLabel("Đến ngày"));
        bar.add(toField);
        bar.add(show);

        JPanel grid = new JPanel(new GridLayout(6, 2, 12, 10));
        grid.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        row(grid, "Số hóa đơn đã thanh toán", invoiceCount);
        row(grid, "Tiền phòng", roomRevenue);
        row(grid, "Tiền dịch vụ", serviceRevenue);
        row(grid, "Giảm giá", discount);
        row(grid, "Thuế", tax);
        row(grid, "Tổng doanh thu", total);
        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.add(grid, BorderLayout.NORTH);

        add(bar, BorderLayout.NORTH);
        add(gridWrapper, BorderLayout.CENTER);
        showReport();
    }

    private static JLabel value() {
        JLabel label = new JLabel("–", SwingConstants.RIGHT);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    private static void row(JPanel grid, String title, JLabel value) {
        grid.add(new JLabel(title));
        grid.add(value);
    }

    @Override
    public void refresh() {
        showReport();
    }

    void showReport() {
        UiUtils.run(this, () -> {
            RevenueReport r = context.getRevenue().report(UiUtils.parseDate(fromField.getText(), "Từ ngày"),
                    UiUtils.parseDate(toField.getText(), "Đến ngày"));
            lastReport = r;
            invoiceCount.setText(Integer.toString(r.invoiceCount()));
            roomRevenue.setText(UiUtils.formatMoney(r.roomRevenue()));
            serviceRevenue.setText(UiUtils.formatMoney(r.serviceRevenue()));
            discount.setText(UiUtils.formatMoney(r.discount()));
            tax.setText(UiUtils.formatMoney(r.tax()));
            total.setText(UiUtils.formatMoney(r.total()));
        });
    }
}
