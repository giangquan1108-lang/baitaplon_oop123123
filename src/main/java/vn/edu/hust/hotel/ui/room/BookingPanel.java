package vn.edu.hust.hotel.ui.room;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.List;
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
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiRenderers;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC02 – Tìm phòng trống, UC03 – Đặt phòng.
 */
public class BookingPanel extends JPanel implements Refreshable {

    /** Một phòng trống tìm được, kèm tiền phòng dự kiến cho khoảng ngày đã tìm. */
    record Offer(Room room, long quote) {
    }

    /** Điều kiện của lần tìm gần nhất; đặt phòng dùng đúng điều kiện này dù ô nhập đã bị sửa sau đó. */
    record Search(RoomType type, LocalDate from, LocalDate to, int guests) {
    }

    private final AppContext context;
    final JComboBox<RoomType> typeBox = new JComboBox<>();
    final JTextField fromField = new JTextField(9);
    final JTextField toField = new JTextField(9);
    final JTextField guestsField = new JTextField("1", 3);
    final JComboBox<Guest> guestBox = new JComboBox<>();
    final TablePanel<Offer> table = new TablePanel<>(List.of(
            column("Phòng", (Offer o) -> o.room().getNumber()),
            column("Loại", (Offer o) -> o.room().getType().getDisplayName()),
            column("Sức chứa", (Offer o) -> o.room().getCapacity()),
            column("Giá cơ bản / đêm", (Offer o) -> UiUtils.formatMoney(o.room().getBasePrice())),
            column("Tiện nghi", (Offer o) -> String.join(", ", o.room().getAmenities())),
            column("Tiền phòng dự kiến", (Offer o) -> UiUtils.formatMoney(o.quote()))));
    private final JLabel resultLabel = new JLabel(" ");
    private Search lastSearch;

    public BookingPanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        typeBox.addItem(null);
        for (RoomType type : RoomType.values()) {
            typeBox.addItem(type);
        }
        typeBox.setRenderer(UiRenderers.displayName(RoomType::getDisplayName, "Tất cả"));
        LocalDate today = LocalDate.now(context.getClock());
        fromField.setText(UiUtils.formatDate(today));
        toField.setText(UiUtils.formatDate(today.plusDays(1)));
        guestBox.setRenderer(UiRenderers.displayName((Guest g) -> g.getId() + " – " + g.getFullName()
                + " (" + g.getIdNumber() + ")", "— chọn khách —"));

        JButton searchButton = new JButton("Tìm phòng trống");
        searchButton.addActionListener(e -> search());
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        searchBar.setBorder(BorderFactory.createTitledBorder("Tìm phòng trống (ngày dạng dd/MM/yyyy)"));
        searchBar.add(new JLabel("Loại phòng"));
        searchBar.add(typeBox);
        searchBar.add(new JLabel("Nhận phòng"));
        searchBar.add(fromField);
        searchBar.add(new JLabel("Trả phòng"));
        searchBar.add(toField);
        searchBar.add(new JLabel("Số khách"));
        searchBar.add(guestsField);
        searchBar.add(searchButton);

        JButton bookButton = new JButton("Đặt phòng đã chọn");
        bookButton.addActionListener(e -> book());
        JPanel bookBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bookBar.setBorder(BorderFactory.createTitledBorder("Đặt phòng"));
        bookBar.add(new JLabel("Khách"));
        bookBar.add(guestBox);
        bookBar.add(bookButton);
        bookBar.add(resultLabel);

        add(searchBar, BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        add(bookBar, BorderLayout.SOUTH);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> {
            String selectedId = guestBox.getSelectedItem() instanceof Guest g ? g.getId() : null;
            guestBox.removeAllItems();
            guestBox.addItem(null);
            for (Guest guest : context.getGuests().listAll()) {
                guestBox.addItem(guest);
                if (guest.getId().equals(selectedId)) {
                    guestBox.setSelectedItem(guest);
                }
            }
        });
    }

    void search() {
        UiUtils.run(this, () -> {
            Search s = new Search((RoomType) typeBox.getSelectedItem(),
                    UiUtils.parseDate(fromField.getText(), "Ngày nhận phòng"),
                    UiUtils.parseDate(toField.getText(), "Ngày trả phòng"),
                    UiUtils.parsePositiveInt(guestsField.getText(), "Số khách"));
            List<Offer> offers = context.getReservations().findAvailableRooms(s.type(), s.from(), s.to(), s.guests())
                    .stream()
                    .map(room -> new Offer(room, context.getReservations().quote(room.getNumber(), s.from(), s.to())))
                    .toList();
            lastSearch = s;
            table.setRows(offers);
            resultLabel.setText("Tìm thấy " + offers.size() + " phòng trống cho " + (s.to().toEpochDay()
                    - s.from().toEpochDay()) + " đêm.");
        });
    }

    void book() {
        UiUtils.run(this, () -> {
            Optional<Offer> offer = table.getSelected();
            if (lastSearch == null || offer.isEmpty()) {
                throw new ValidationException("Hãy tìm phòng trống và chọn một phòng trong bảng");
            }
            if (!(guestBox.getSelectedItem() instanceof Guest guest)) {
                throw new ValidationException("Hãy chọn khách đặt phòng (thêm khách mới ở tab Khách hàng)");
            }
            Reservation r = context.getReservations().book(guest.getId(), offer.get().room().getNumber(),
                    lastSearch.from(), lastSearch.to(), lastSearch.guests());
            UiUtils.showInfo(this, "Đã đặt phòng " + r.getRoomNumber() + " cho " + guest.getFullName()
                    + "\nMã đặt phòng: " + r.getId()
                    + "\nTừ " + UiUtils.formatDate(r.getCheckInDate()) + " đến " + UiUtils.formatDate(r.getCheckOutDate())
                    + "\nTiền phòng dự kiến: " + UiUtils.formatMoney(offer.get().quote()));
            search();
        });
    }
}
