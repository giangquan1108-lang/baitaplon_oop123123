package vn.edu.hust.hotel.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import vn.edu.hust.hotel.exception.ValidationException;

class InvoiceBuilderTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 3, 12, 0);

    private static Invoice.Builder base() {
        return Invoice.builder()
                .id("INV0001")
                .reservationId("R001")
                .guestId("G0001")
                .roomNumber("101")
                .stayPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3))
                .roomCharge(1_000_000)
                .taxRate(0.1)
                .createdAt(CREATED);
    }

    @Test
    void computesTotalsFromRoomServicesDiscountAndTax() {
        Invoice invoice = base()
                .addServiceLine(new InvoiceLine("Bữa sáng", 2, 150_000))
                .addServiceLine(new InvoiceLine("Giặt ủi", 1, 50_000))
                .discount(100_000)
                .build();

        assertEquals(350_000, invoice.getServiceTotal());
        assertEquals(1_350_000, invoice.getSubtotal());
        assertEquals(100_000, invoice.getDiscount());
        assertEquals(125_000, invoice.getTax());
        assertEquals(1_375_000, invoice.getTotal());
        assertEquals(InvoiceStatus.UNPAID, invoice.getStatus());
        assertEquals(2, invoice.getServiceLines().size());
    }

    @Test
    void fromCheckoutCopiesEventData() {
        CheckoutEvent event = new CheckoutEvent("R009", "G0007", "305",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12), 2_400_000);

        Invoice invoice = Invoice.builder().id("INV0002").fromCheckout(event).taxRate(0).createdAt(CREATED).build();

        assertEquals("R009", invoice.getReservationId());
        assertEquals("G0007", invoice.getGuestId());
        assertEquals("305", invoice.getRoomNumber());
        assertEquals(LocalDate.of(2026, 12, 10), invoice.getCheckInDate());
        assertEquals(2_400_000, invoice.getTotal());
    }

    @Test
    void roundsTaxHalfUpToWholeDong() {
        // 15 * 0.1 = 1.5 -> 2 đồng
        assertEquals(2, base().roomCharge(15).build().getTax());
        // 14 * 0.1 = 1.4 -> 1 đồng
        assertEquals(1, base().roomCharge(14).build().getTax());
        // 333_335 * 0.08 = 26_666.8 -> 26_667 đồng
        assertEquals(26_667, base().roomCharge(333_335).taxRate(0.08).build().getTax());
    }

    @Test
    void rejectsMissingReservationId() {
        assertThrows(ValidationException.class, () -> base().reservationId(null).build());
        assertThrows(ValidationException.class, () -> base().reservationId("  ").build());
    }

    @Test
    void rejectsMissingRoomCharge() {
        Invoice.Builder builder = Invoice.builder()
                .id("INV0001").reservationId("R001").guestId("G0001").roomNumber("101")
                .stayPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3))
                .createdAt(CREATED);

        assertThrows(ValidationException.class, builder::build);
    }

    @Test
    void rejectsNegativeDiscountOrDiscountAboveSubtotal() {
        assertThrows(ValidationException.class, () -> base().discount(-1).build());
        assertThrows(ValidationException.class, () -> base().discount(1_000_001).build());
    }

    @Test
    void allowsDiscountEqualToSubtotal() {
        Invoice invoice = base().discount(1_000_000).build();

        assertEquals(0, invoice.getTax());
        assertEquals(0, invoice.getTotal());
    }

    @Test
    void rejectsInvalidServiceLineAndTaxRate() {
        assertThrows(ValidationException.class, () -> base().addServiceLine(new InvoiceLine("X", 0, 10)));
        assertThrows(ValidationException.class, () -> base().addServiceLine(new InvoiceLine("X", 1, -10)));
        assertThrows(ValidationException.class, () -> base().taxRate(1.5).build());
    }

    @Test
    void toBuilderRebuildsWithNewDiscountKeepingEverythingElse() {
        Invoice original = base().addServiceLine(new InvoiceLine("Bữa sáng", 1, 200_000)).build();

        Invoice changed = original.toBuilder().discount(200_000).build();

        assertEquals(original.getId(), changed.getId());
        assertEquals(original.getCreatedAt(), changed.getCreatedAt());
        assertEquals(original.getServiceLines(), changed.getServiceLines());
        assertEquals(100_000, changed.getTax());
        assertEquals(1_100_000, changed.getTotal());
    }

    @Test
    void markPaidOnlyOnce() {
        Invoice invoice = base().build();

        invoice.markPaid();

        assertTrue(invoice.isPaid());
        assertThrows(ValidationException.class, invoice::markPaid);
    }

    @Test
    void serviceLinesCannotBeModifiedFromOutside() {
        Invoice invoice = base().addServiceLine(new InvoiceLine("Bữa sáng", 1, 1)).build();
        List<InvoiceLine> lines = invoice.getServiceLines();

        assertThrows(UnsupportedOperationException.class, () -> lines.add(new InvoiceLine("Y", 1, 1)));
        assertSame(lines, invoice.getServiceLines());
    }
}
