package vn.edu.hust.hotel.ui.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.AppContext;
import vn.edu.hust.hotel.TestContexts;
import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.ui.RecordingDialogs;

/**
 * Thao tác trên các màn hình phân hệ 2 bằng cách gọi hàm của panel. Ngày giả lập là thứ Hai 14/12/2026.
 */
class CustomerScreensTest {

    @TempDir
    Path tempDir;

    private AppContext context;
    private RecordingDialogs dialogs;

    @BeforeEach
    void setUp() {
        context = TestContexts.withSampleData(tempDir, LocalDateTime.of(2026, 12, 14, 9, 0));
        dialogs = RecordingDialogs.install();
    }

    @AfterEach
    void tearDown() {
        RecordingDialogs.uninstall();
    }

    private Reservation checkedIn(String room) {
        Guest guest = context.getGuests().listAll().get(0);
        Reservation r = context.getReservations().book(guest.getId(), room,
                LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15), 1);
        return context.getStays().checkIn(r.getId());
    }

    @Test
    void guestPanelAddsSearchesAndUpdates() {
        GuestPanel panel = new GuestPanel(context);
        int before = panel.table.getRows().size();
        panel.nameField.setText("Phạm Thị Hồng");
        panel.idNumberField.setText("079300112233");
        panel.phoneField.setText("0901 234 567");
        panel.addGuest();

        assertNull(dialogs.lastError());
        assertEquals(before + 1, panel.table.getRows().size());
        String newId = panel.table.getSelected().orElseThrow().getId();

        panel.searchField.setText("hong");
        panel.refresh();
        assertEquals(1, panel.table.getRows().size());

        panel.table.select(panel.table.getRows().get(0));
        panel.emailField.setText("hong@example.com");
        panel.updateGuest();
        assertEquals("hong@example.com", context.getGuests().getGuest(newId).getEmail());

        panel.idNumberField.setText("12");
        panel.updateGuest();
        assertTrue(dialogs.lastError().contains("Số giấy tờ"), dialogs.lastError());
    }

    @Test
    void updateWithoutSelectionIsRejected() {
        GuestPanel panel = new GuestPanel(context);
        panel.nameField.setText("Ai đó");
        panel.updateGuest();

        assertTrue(dialogs.lastError().contains("chọn khách"), dialogs.lastError());
    }

    @Test
    void serviceUsageNeedsStayAndValidQuantity() {
        ServiceUsagePanel panel = new ServiceUsagePanel(context);
        panel.recordUsage();
        assertTrue(dialogs.lastError().contains("lượt lưu trú"), dialogs.lastError());

        Reservation stay = checkedIn("201");
        panel.refresh();
        panel.stayBox.setSelectedIndex(1);
        panel.recordUsage();
        assertTrue(dialogs.lastError().contains("dịch vụ"), dialogs.lastError());

        panel.serviceBox.setSelectedIndex(1);
        panel.quantityField.setText("0");
        panel.recordUsage();
        assertTrue(dialogs.lastError().contains("Số lượng"), dialogs.lastError());
        assertTrue(context.getUsages().listByReservation(stay.getId()).isEmpty());
    }

    @Test
    void recordsServiceAndShowsTotal() {
        Reservation stay = checkedIn("201");
        ServiceUsagePanel panel = new ServiceUsagePanel(context);
        panel.stayBox.setSelectedIndex(1);
        for (int i = 1; i < panel.serviceBox.getItemCount(); i++) {
            if (panel.serviceBox.getItemAt(i).getCode().equals("BF01")) {
                panel.serviceBox.setSelectedIndex(i);
            }
        }
        panel.quantityField.setText("2");
        panel.recordUsage();

        assertNull(dialogs.lastError());
        assertEquals(1, panel.table.getRows().size());
        assertEquals(300_000, context.getUsages().totalForReservation(stay.getId()));
        assertTrue(panel.totalLabel.getText().contains("300.000 đ"), panel.totalLabel.getText());
    }

    @Test
    void discontinuedServicesAreNotOffered() {
        ServiceUsagePanel panel = new ServiceUsagePanel(context);
        for (int i = 1; i < panel.serviceBox.getItemCount(); i++) {
            assertTrue(panel.serviceBox.getItemAt(i).isActive());
        }
        assertEquals(context.getCatalog().listActive().size() + 1, panel.serviceBox.getItemCount());
    }

    @Test
    void catalogPanelAddsUpdatesAndDiscontinues() {
        ServiceCatalogPanel panel = new ServiceCatalogPanel(context);
        panel.codeField.setText("sp02");
        panel.nameField.setText("Xông hơi");
        panel.categoryBox.setSelectedItem(ServiceCategory.SPA);
        panel.priceField.setText("200.000 đ");
        panel.addService();

        assertNull(dialogs.lastError());
        ServiceItem item = context.getCatalog().getService("SP02");
        assertEquals(200_000, item.getUnitPrice());

        panel.priceField.setText("250000");
        panel.updateService();
        assertEquals(250_000, context.getCatalog().getService("SP02").getUnitPrice());

        panel.discontinueService();
        assertFalse(context.getCatalog().getService("SP02").isActive());
        panel.reactivateService();
        assertTrue(context.getCatalog().getService("SP02").isActive());

        panel.priceField.setText("0");
        panel.updateService();
        assertTrue(dialogs.lastError() != null);
    }

    @Test
    void checkoutInvoiceCanBeDiscountedAndPaidInCash() {
        Reservation stay = checkedIn("201");
        context.getUsages().recordUsage(stay.getId(), "BF01", 2);
        context.getStays().checkOut(stay.getId());

        InvoicePanel panel = new InvoicePanel(context);
        assertEquals(1, panel.table.getRows().size());
        Invoice invoice = panel.table.getRows().get(0);
        panel.table.select(invoice);
        assertTrue(panel.detail.getText().contains("Bữa sáng"), panel.detail.getText());
        // 1 đêm Deluxe 800.000 + 2 bữa sáng 300.000 = 1.100.000; thuế 8% theo cấu hình test.
        assertEquals(1_188_000, invoice.getTotal());

        panel.discountField.setText("100.000");
        panel.applyDiscount();
        Invoice discounted = context.getInvoices().getInvoice(invoice.getId());
        assertEquals(1_080_000, discounted.getTotal());
        assertTrue(panel.detail.getText().contains("1.080.000 đ"), panel.detail.getText());

        panel.methodBox.setSelectedItem(PaymentMethod.CASH);
        panel.receivedField.setText("1.200.000");
        panel.pay();

        assertNull(dialogs.lastError());
        assertTrue(dialogs.lastInfo().contains("120.000 đ"), dialogs.lastInfo());
        assertTrue(context.getInvoices().getInvoice(invoice.getId()).isPaid());
        assertTrue(panel.table.getRows().isEmpty(), "Hóa đơn đã trả không còn trong danh sách chưa thanh toán");

        panel.unpaidOnly.setSelected(false);
        panel.refresh();
        assertEquals(1, panel.table.getRows().size());

        RevenuePanel revenue = new RevenuePanel(context);
        assertEquals(1, revenue.lastReport.invoiceCount());
        assertEquals(1_080_000, revenue.lastReport.total());
        assertTrue(revenue.total.getText().contains("1.080.000 đ"));
    }

    @Test
    void cardPaymentMustBeExactAndCancelledConfirmPaysNothing() {
        Reservation stay = checkedIn("101");
        context.getStays().checkOut(stay.getId());
        InvoicePanel panel = new InvoicePanel(context);
        Invoice invoice = panel.table.getRows().get(0);
        panel.table.select(invoice);

        panel.methodBox.setSelectedItem(PaymentMethod.CARD);
        panel.receivedField.setText(Long.toString(invoice.getTotal() + 1000));
        panel.pay();
        assertTrue(dialogs.lastError().contains("đúng số tiền"), dialogs.lastError());

        dialogs.answer = false;
        panel.receivedField.setText(Long.toString(invoice.getTotal()));
        panel.pay();
        assertFalse(context.getInvoices().getInvoice(invoice.getId()).isPaid());

        dialogs.answer = true;
        panel.pay();
        assertTrue(context.getInvoices().getInvoice(invoice.getId()).isPaid());
    }

    @Test
    void revenueRejectsBadDates() {
        RevenuePanel revenue = new RevenuePanel(context);
        revenue.fromField.setText("32/12/2026");
        revenue.showReport();

        assertTrue(dialogs.lastError().contains("Từ ngày"), dialogs.lastError());
    }
}
