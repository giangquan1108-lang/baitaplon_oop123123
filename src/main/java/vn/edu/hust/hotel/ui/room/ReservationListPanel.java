package vn.edu.hust.hotel.ui.room;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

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
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiRenderers;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * Danh sách đặt phòng, lọc theo trạng thái và từ khóa; UC04 – Hủy đặt phòng.
 */
public class ReservationListPanel extends JPanel implements Refreshable {

    private final AppContext context;
    private final Map<String, String> guestNames = new HashMap<>();
    final JComboBox<ReservationStatus> statusBox = new JComboBox<>();
    final JTextField keywordField = new JTextField(16);
    final TablePanel<Reservation> table = new TablePanel<>(List.of(
            column("Mã", Reservation::getId),
            column("Khách", (Reservation r) -> guestNames.getOrDefault(r.getGuestId(), r.getGuestId())),
            column("Phòng", Reservation::getRoomNumber),
            column("Loại", (Reservation r) -> r.getRoomType().getDisplayName()),
            column("Nhận phòng", (Reservation r) -> UiUtils.formatDate(r.getCheckInDate())),
            column("Trả phòng", (Reservation r) -> UiUtils.formatDate(r.getCheckOutDate())),
            column("Số đêm", Reservation::plannedNights),
            column("Số khách", Reservation::getNumberOfGuests),
            column("Trạng thái", (Reservation r) -> r.getStatus().getDisplayName())));

    public ReservationListPanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        statusBox.addItem(null);
        for (ReservationStatus status : ReservationStatus.values()) {
            statusBox.addItem(status);
        }
        statusBox.setRenderer(UiRenderers.displayName(ReservationStatus::getDisplayName, "Tất cả"));
        statusBox.addActionListener(e -> refresh());
        keywordField.addActionListener(e -> refresh());
        JButton filter = new JButton("Lọc");
        filter.addActionListener(e -> refresh());
        JButton cancel = new JButton("Hủy đặt phòng đã chọn");
        cancel.addActionListener(e -> cancelSelected());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bar.add(new JLabel("Trạng thái"));
        bar.add(statusBox);
        bar.add(new JLabel("Mã, phòng hoặc tên khách"));
        bar.add(keywordField);
        bar.add(filter);
        bar.add(cancel);

        add(bar, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> {
            guestNames.clear();
            for (Guest guest : context.getGuests().listAll()) {
                guestNames.put(guest.getId(), guest.getFullName());
            }
            ReservationStatus status = (ReservationStatus) statusBox.getSelectedItem();
            String keyword = keywordField.getText().trim().toLowerCase(Locale.ROOT);
            List<Reservation> rows = (status == null
                    ? context.getReservations().listAll()
                    : context.getReservations().listByStatus(status)).stream()
                    .filter(r -> keyword.isEmpty() || matches(r, keyword))
                    .sorted(Comparator.comparing(Reservation::getCheckInDate).reversed()
                            .thenComparing(Reservation::getId))
                    .toList();
            table.setRows(rows);
        });
    }

    private boolean matches(Reservation r, String keyword) {
        String guest = guestNames.getOrDefault(r.getGuestId(), "").toLowerCase(Locale.ROOT);
        return r.getId().toLowerCase(Locale.ROOT).contains(keyword)
                || r.getRoomNumber().toLowerCase(Locale.ROOT).contains(keyword)
                || guest.contains(keyword);
    }

    void cancelSelected() {
        UiUtils.run(this, () -> {
            Optional<Reservation> selected = table.getSelected();
            if (selected.isEmpty()) {
                throw new ValidationException("Hãy chọn một đặt phòng trong bảng");
            }
            Reservation r = selected.get();
            if (UiUtils.confirm(this, "Hủy " + r + "?")) {
                context.getReservations().cancel(r.getId());
                refresh();
            }
        });
    }
}
