package vn.edu.hust.hotel.ui.room;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.exception.HotelException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC05 – Nhận phòng, UC06 – Trả phòng. Trả phòng xong, hóa đơn do phân hệ 2 lập tự động được báo ngay,
 * và phòng vừa trả hiện ở dòng "Phòng chờ dọn".
 */
public class StayPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Map<String, String> guestNames = new HashMap<>();
    final TablePanel<Reservation> arrivals = new TablePanel<>(columns(false));
    final TablePanel<Reservation> inHouse = new TablePanel<>(columns(true));
    final JComboBox<String> cleaningBox = new JComboBox<>();
    private final JButton cleaned = new JButton("Đã dọn xong");

    public StayPanel(AppContext context) {
        super(new BorderLayout(0, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton checkIn = new JButton("Nhận phòng");
        checkIn.addActionListener(e -> checkInSelected());
        JButton checkOut = new JButton("Trả phòng");
        checkOut.addActionListener(e -> checkOutSelected());

        cleaned.addActionListener(e -> markCleaned());

        JPanel tables = new JPanel(new GridLayout(2, 1, 0, 8));
        tables.add(section("Chờ nhận phòng", arrivals, checkIn));
        tables.add(section("Khách đang ở", inHouse, checkOut));
        JPanel cleaning = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        cleaning.add(new JLabel("Phòng chờ dọn"));
        cleaning.add(cleaningBox);
        cleaning.add(cleaned);
        add(tables, BorderLayout.CENTER);
        add(cleaning, BorderLayout.SOUTH);
        refresh();
    }

    private List<vn.edu.hust.hotel.ui.ListTableModel.Column<Reservation>> columns(boolean inHouse) {
        return List.of(
                column("Mã", Reservation::getId),
                column("Khách", (Reservation r) -> guestNames.getOrDefault(r.getGuestId(), r.getGuestId())),
                column("Phòng", Reservation::getRoomNumber),
                column("Loại", (Reservation r) -> r.getRoomType().getDisplayName()),
                column("Nhận phòng", (Reservation r) -> UiUtils.formatDate(r.getCheckInDate())),
                column("Trả phòng", (Reservation r) -> UiUtils.formatDate(r.getCheckOutDate())),
                column("Số khách", Reservation::getNumberOfGuests),
                inHouse
                        ? column("Nhận lúc", (Reservation r) -> UiUtils.formatDateTime(r.getCheckedInAt()))
                        : column("Đặt lúc", (Reservation r) -> UiUtils.formatDateTime(r.getCreatedAt())));
    }

    private static JPanel section(String title, JPanel table, JButton action) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(action);
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(table, BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> {
            guestNames.clear();
            for (Guest guest : context.getGuests().listAll()) {
                guestNames.put(guest.getId(), guest.getFullName());
            }
            Comparator<Reservation> byDate = Comparator.comparing(Reservation::getCheckInDate)
                    .thenComparing(Reservation::getId);
            arrivals.setRows(context.getReservations().listByStatus(ReservationStatus.BOOKED).stream()
                    .sorted(byDate).toList());
            inHouse.setRows(context.getStays().listCurrentStays().stream().sorted(byDate).toList());
            cleaningBox.removeAllItems();
            context.getHousekeeping().listPending().forEach(cleaningBox::addItem);
            cleaned.setEnabled(cleaningBox.getItemCount() > 0);
        });
    }

    void checkInSelected() {
        UiUtils.run(this, () -> {
            Reservation r = require(arrivals.getSelected(), "chờ nhận phòng");
            Reservation updated = context.getStays().checkIn(r.getId());
            refresh();
            UiUtils.showInfo(this, "Khách " + guestNames.getOrDefault(r.getGuestId(), r.getGuestId())
                    + " đã nhận phòng " + updated.getRoomNumber() + ".");
        });
    }

    void checkOutSelected() {
        UiUtils.run(this, () -> {
            Reservation r = require(inHouse.getSelected(), "khách đang ở");
            if (!UiUtils.confirm(this, "Trả phòng " + r.getRoomNumber() + " cho khách "
                    + guestNames.getOrDefault(r.getGuestId(), r.getGuestId()) + "?")) {
                return;
            }
            Reservation done;
            try {
                done = context.getStays().checkOut(r.getId());
            } catch (HotelException e) {
                // Phòng đã được trả nhưng bước lập hóa đơn lỗi: vẫn làm mới danh sách rồi báo lỗi.
                refresh();
                throw e;
            }
            refresh();
            Optional<Invoice> invoice = context.getInvoices().findByReservation(done.getId());
            String message = "Đã trả phòng " + done.getRoomNumber() + ". Tiền phòng: "
                    + UiUtils.formatMoney(done.getRoomCharge()) + ".";
            if (invoice.isPresent()) {
                message += "\nHóa đơn " + invoice.get().getId() + " đã được lập, tổng cộng "
                        + UiUtils.formatMoney(invoice.get().getTotal())
                        + ".\nThu tiền ở tab Hóa đơn.";
            }
            UiUtils.showInfo(this, message);
        });
    }

    void markCleaned() {
        UiUtils.run(this, () -> {
            String room = (String) cleaningBox.getSelectedItem();
            if (room != null) {
                context.getHousekeeping().markCleaned(room);
                refresh();
            }
        });
    }

    private static Reservation require(Optional<Reservation> selected, String list) {
        return selected.orElseThrow(() -> new ValidationException("Hãy chọn một dòng trong danh sách " + list));
    }
}
