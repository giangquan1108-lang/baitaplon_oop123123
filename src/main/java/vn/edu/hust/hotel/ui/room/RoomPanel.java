package vn.edu.hust.hotel.ui.room;

import static vn.edu.hust.hotel.ui.ListTableModel.column;

import java.awt.BorderLayout;
import java.time.MonthDay;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.service.pricing.FlatRatePricing;
import vn.edu.hust.hotel.service.pricing.HolidayPricing;
import vn.edu.hust.hotel.service.pricing.PeakSeasonPricing;
import vn.edu.hust.hotel.service.pricing.PricingStrategy;
import vn.edu.hust.hotel.service.pricing.WeekendSurchargePricing;
import vn.edu.hust.hotel.ui.FormPanel;
import vn.edu.hust.hotel.ui.Refreshable;
import vn.edu.hust.hotel.ui.TablePanel;
import vn.edu.hust.hotel.ui.UiRenderers;
import vn.edu.hust.hotel.ui.UiUtils;

/**
 * UC01 – Quản lý danh sách phòng, kèm chọn cách tính giá phòng (mẫu Strategy).
 */
public class RoomPanel extends JPanel implements Refreshable {

    /** Các cách tính giá quản lý có thể chọn. */
    static final List<PricingStrategy> STRATEGIES = List.of(
            new FlatRatePricing(),
            new WeekendSurchargePricing(0.20),
            new PeakSeasonPricing(MonthDay.of(6, 1), MonthDay.of(8, 31), 0.30),
            new HolidayPricing(HolidayPricing.SOLAR_HOLIDAYS, 0.50));

    private final AppContext context;
    final TablePanel<Room> table = new TablePanel<>(List.of(
            column("Số phòng", Room::getNumber),
            column("Loại", r -> r.getType().getDisplayName()),
            column("Sức chứa", Room::getCapacity),
            column("Giá cơ bản / đêm", r -> UiUtils.formatMoney(r.getBasePrice())),
            column("Tiện nghi", r -> String.join(", ", r.getAmenities())),
            column("Trạng thái", r -> r.isActive() ? "Đang sử dụng" : "Ngừng sử dụng")));
    final JTextField numberField = new JTextField(10);
    final JComboBox<RoomType> typeBox = new JComboBox<>(RoomType.values());
    final JTextField priceField = new JTextField(12);
    final JComboBox<PricingStrategy> strategyBox = new JComboBox<>();

    public RoomPanel(AppContext context) {
        super(new BorderLayout(8, 8));
        this.context = context;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        typeBox.setRenderer(UiRenderers.displayName(RoomType::getDisplayName));
        JButton add = new JButton("Thêm phòng");
        JButton update = new JButton("Cập nhật");
        JButton deactivate = new JButton("Ngừng sử dụng");
        JButton reactivate = new JButton("Dùng lại");
        JButton clear = new JButton("Nhập mới");
        add.addActionListener(e -> addRoom());
        update.addActionListener(e -> updateRoom());
        deactivate.addActionListener(e -> deactivateRoom());
        reactivate.addActionListener(e -> reactivateRoom());
        clear.addActionListener(e -> clearForm());

        FormPanel form = new FormPanel("Thông tin phòng")
                .addRow("Số phòng", numberField)
                .addRow("Loại phòng", typeBox)
                .addRow("Giá cơ bản / đêm", priceField)
                .addButtons(add, update)
                .addButtons(deactivate, reactivate, clear);

        for (PricingStrategy s : STRATEGIES) {
            strategyBox.addItem(s);
        }
        strategyBox.setRenderer(UiRenderers.displayName(PricingStrategy::getName));
        JButton apply = new JButton("Áp dụng");
        apply.addActionListener(e -> applyStrategy());
        FormPanel pricing = new FormPanel("Cách tính giá phòng")
                .addRow("Đang dùng", strategyBox)
                .addButtons(apply);

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.add(form);
        side.add(pricing);
        JPanel sideWrapper = new JPanel(new BorderLayout());
        sideWrapper.add(side, BorderLayout.NORTH);

        table.onSelectionChanged(this::showRoom);
        add(table, BorderLayout.CENTER);
        add(sideWrapper, BorderLayout.EAST);
        refresh();
    }

    @Override
    public void refresh() {
        UiUtils.run(this, () -> table.setRows(context.getRooms().listAll()));
        PricingStrategy current = context.getPricing().getStrategy();
        for (int i = 0; i < strategyBox.getItemCount(); i++) {
            if (strategyBox.getItemAt(i).getClass() == current.getClass()) {
                strategyBox.setSelectedIndex(i);
            }
        }
    }

    private void showRoom(Optional<Room> selected) {
        selected.ifPresent(room -> {
            numberField.setText(room.getNumber());
            typeBox.setSelectedItem(room.getType());
            priceField.setText(UiUtils.formatMoney(room.getBasePrice()));
        });
    }

    void addRoom() {
        UiUtils.run(this, () -> {
            Room room = context.getRooms().addRoom(numberField.getText(), selectedType(),
                    UiUtils.parseMoney(priceField.getText(), "Giá phòng"));
            refresh();
            table.select(room);
            UiUtils.showInfo(this, "Đã thêm " + room);
        });
    }

    void updateRoom() {
        UiUtils.run(this, () -> {
            Room room = context.getRooms().updateRoom(numberField.getText(), selectedType(),
                    UiUtils.parseMoney(priceField.getText(), "Giá phòng"));
            refresh();
            table.select(room);
            UiUtils.showInfo(this, "Đã cập nhật " + room);
        });
    }

    void deactivateRoom() {
        UiUtils.run(this, () -> {
            String number = numberField.getText();
            if (UiUtils.confirm(this, "Ngừng sử dụng phòng " + number.trim() + "?")) {
                Room room = context.getRooms().deactivate(number);
                refresh();
                table.select(room);
            }
        });
    }

    void reactivateRoom() {
        UiUtils.run(this, () -> {
            Room room = context.getRooms().reactivate(numberField.getText());
            refresh();
            table.select(room);
        });
    }

    void applyStrategy() {
        PricingStrategy strategy = (PricingStrategy) strategyBox.getSelectedItem();
        UiUtils.run(this, () -> {
            context.getRooms().changePricing(strategy);
            UiUtils.showInfo(this, "Từ giờ giá phòng được tính theo: " + strategy.getName()
                    + ".\nCách tính này áp dụng cho tới khi tắt chương trình.");
        });
    }

    private void clearForm() {
        table.getTable().clearSelection();
        numberField.setText("");
        priceField.setText("");
        typeBox.setSelectedIndex(0);
    }

    private RoomType selectedType() {
        return (RoomType) typeBox.getSelectedItem();
    }
}
