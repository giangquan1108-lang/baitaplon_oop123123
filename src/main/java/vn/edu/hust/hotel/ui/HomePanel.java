package vn.edu.hust.hotel.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;

/**
 * Trang chủ: vài con số tổng quan của ngày hôm nay.
 */
public class HomePanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final JLabel dateLabel = new JLabel();
    private final JLabel activeRooms = valueLabel();
    private final JLabel currentStays = valueLabel();
    private final JLabel arrivalsToday = valueLabel();
    private final JLabel unpaidInvoices = valueLabel();

    public HomePanel(AppContext context) {
        super(new BorderLayout(0, 16));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        dateLabel.setFont(dateLabel.getFont().deriveFont(Font.BOLD, 18f));
        add(dateLabel, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.add(card("Phòng đang sử dụng", activeRooms));
        cards.add(card("Phòng đang có khách", currentStays));
        cards.add(card("Khách đến hôm nay", arrivalsToday));
        cards.add(card("Hóa đơn chưa thanh toán", unpaidInvoices));
        JPanel top = new JPanel(new BorderLayout());
        top.add(cards, BorderLayout.NORTH);
        add(top, BorderLayout.CENTER);

        refresh();
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel("0", SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 28f));
        return label;
    }

    private static JPanel card(String title, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC8CDD3)),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        card.add(new JLabel(title, SwingConstants.CENTER), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        LocalDate today = LocalDate.now(context.getClock());
        dateLabel.setText("Hôm nay: " + UiUtils.formatDate(today));
        UiUtils.run(this, () -> {
            activeRooms.setText(Integer.toString(context.getRooms().listActive().size()));
            currentStays.setText(Integer.toString(context.getStays().listCurrentStays().size()));
            long arrivals = context.getReservations().listByStatus(ReservationStatus.BOOKED).stream()
                    .map(Reservation::getCheckInDate)
                    .filter(today::equals)
                    .count();
            arrivalsToday.setText(Long.toString(arrivals));
            unpaidInvoices.setText(Integer.toString(context.getInvoices().listUnpaid().size()));
        });
    }
}
