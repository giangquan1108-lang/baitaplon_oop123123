package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Payment;
import vn.edu.hust.hotel.model.PaymentMethod;
import vn.edu.hust.hotel.repository.PaymentRepository;

/**
 * Lưu các lần thanh toán trong file {@code payments.csv}.
 */
public class CsvPaymentRepository extends AbstractCsvRepository<Payment> implements PaymentRepository {

    public static final String FILE_NAME = "payments.csv";
    private static final List<String> HEADER =
            List.of("id", "invoice_id", "method", "amount_due", "amount_received", "paid_at");

    public CsvPaymentRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(Payment p) {
        return List.of(p.id(), p.invoiceId(), p.method().name(), Long.toString(p.amountDue()),
                Long.toString(p.amountReceived()), p.paidAt().toString());
    }

    @Override
    protected Payment fromRow(CsvFile.Row r) {
        return new Payment(r.get(0), r.get(1), PaymentMethod.valueOf(r.get(2).trim()),
                parseLong(r.get(3)), parseLong(r.get(4)), parseDateTime(r.get(5)));
    }

    @Override
    protected String keyOf(Payment payment) {
        return payment.id();
    }

    @Override
    public Optional<Payment> findByInvoiceId(String invoiceId) {
        return findAll().stream().filter(p -> p.invoiceId().equals(invoiceId)).findFirst();
    }

    @Override
    public String nextId() {
        return nextId("PAY");
    }
}
