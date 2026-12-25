package vn.edu.hust.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import vn.edu.hust.hotel.exception.NotFoundException;
import vn.edu.hust.hotel.exception.ValidationException;
import vn.edu.hust.hotel.model.CheckoutEvent;
import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.InvoiceStatus;
import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.repository.csv.CsvInvoiceRepository;
import vn.edu.hust.hotel.repository.csv.CsvPaymentRepository;
import vn.edu.hust.hotel.repository.csv.CsvServiceUsageRepository;

class PaymentServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 12, 5);

    @TempDir
    Path dataDir;

    private PaymentService service;
    private Invoice invoice;

    @BeforeEach
    void setUp() {
        MutableClock clock = new MutableClock(NOW);
        InvoiceService invoices = new InvoiceService(new CsvInvoiceRepository(dataDir),
                new CsvServiceUsageRepository(dataDir), 0.1, clock, TestAccess.ALLOW_ALL);
        invoice = invoices.createInvoice(new CheckoutEvent("R001", "G0001", "101",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), 1_250_000));
        service = new PaymentService(new CsvInvoiceRepository(dataDir), new CsvPaymentRepository(dataDir), clock, TestAccess.ALLOW_ALL);
    }

    @ParameterizedTest
    @EnumSource(PaymentMethod.class)
    void paysExactAmountWithEveryMethod(PaymentMethod method) {
        Payment payment = service.pay(invoice.getId(), method, 1_375_000);

        assertEquals("PAY0001", payment.id());
        assertEquals(method, payment.method());
        assertEquals(1_375_000, payment.amountDue());
        assertEquals(0, payment.change());
        assertEquals(NOW, payment.paidAt());
        Invoice reloaded = new CsvInvoiceRepository(dataDir).findById(invoice.getId()).orElseThrow();
        assertEquals(InvoiceStatus.PAID, reloaded.getStatus());
        assertTrue(service.findByInvoice(invoice.getId()).isPresent());
    }

    @Test
    void cashOverpaymentReturnsChange() {
        Payment payment = service.pay(invoice.getId(), PaymentMethod.CASH, 1_500_000);

        assertEquals(1_500_000, payment.amountReceived());
        assertEquals(125_000, payment.change());
    }

    @Test
    void rejectsInsufficientAmount() {
        assertThrows(ValidationException.class, () -> service.pay(invoice.getId(), PaymentMethod.CASH, 1_374_999));
        assertFalse(service.findByInvoice(invoice.getId()).isPresent());
    }

    @Test
    void cardAndTransferMustMatchTotalExactly() {
        assertThrows(ValidationException.class, () -> service.pay(invoice.getId(), PaymentMethod.CARD, 1_400_000));
        assertThrows(ValidationException.class, () -> service.pay(invoice.getId(), PaymentMethod.TRANSFER, 1_400_000));
    }

    @Test
    void rejectsPayingTwice() {
        service.pay(invoice.getId(), PaymentMethod.CASH, 1_375_000);

        assertThrows(ValidationException.class, () -> service.pay(invoice.getId(), PaymentMethod.CASH, 1_375_000));
        assertEquals(1, new CsvPaymentRepository(dataDir).findAll().size());
    }

    @Test
    void rejectsMissingMethodAndUnknownInvoice() {
        assertThrows(ValidationException.class, () -> service.pay(invoice.getId(), null, 1_375_000));
        assertThrows(NotFoundException.class, () -> service.pay("INV9999", PaymentMethod.CASH, 1));
    }
}
