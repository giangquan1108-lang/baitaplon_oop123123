package vn.edu.hust.hotel.repository.csv;

import static vn.edu.hust.hotel.repository.csv.AbstractCsvRepository.convertRow;
import static vn.edu.hust.hotel.repository.csv.AbstractCsvRepository.parseDate;
import static vn.edu.hust.hotel.repository.csv.AbstractCsvRepository.parseDateTime;
import static vn.edu.hust.hotel.repository.csv.AbstractCsvRepository.parseDouble;
import static vn.edu.hust.hotel.repository.csv.AbstractCsvRepository.parseInt;
import static vn.edu.hust.hotel.repository.csv.AbstractCsvRepository.parseLong;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import vn.edu.hust.hotel.model.Invoice;
import vn.edu.hust.hotel.model.InvoiceLine;
import vn.edu.hust.hotel.model.InvoiceStatus;
import vn.edu.hust.hotel.repository.InvoiceRepository;

/**
 * Lưu hóa đơn trong hai file: {@code invoices.csv} (mỗi hóa đơn một dòng) và
 * {@code invoice_lines.csv} (các dòng dịch vụ, nối với hóa đơn qua mã hóa đơn).
 * Thuế và tổng tiền không lưu mà được {@link Invoice.Builder} tính lại khi đọc.
 */
public class CsvInvoiceRepository implements InvoiceRepository {

    public static final String FILE_NAME = "invoices.csv";
    public static final String LINES_FILE_NAME = "invoice_lines.csv";
    private static final List<String> HEADER = List.of("id", "reservation_id", "guest_id", "room_number",
            "check_in", "check_out", "room_charge", "discount", "tax_rate", "created_at", "status");
    private static final List<String> LINES_HEADER =
            List.of("invoice_id", "line_no", "description", "quantity", "unit_price");

    private final Path invoicesFile;
    private final Path linesFile;

    public CsvInvoiceRepository(Path dataDir) {
        this.invoicesFile = dataDir.resolve(FILE_NAME);
        this.linesFile = dataDir.resolve(LINES_FILE_NAME);
    }

    private record StoredLine(String invoiceId, int lineNo, InvoiceLine line) {
    }

    @Override
    public List<Invoice> findAll() {
        Map<String, List<StoredLine>> linesByInvoice = new LinkedHashMap<>();
        for (CsvFile.Row row : CsvFile.read(linesFile, LINES_HEADER.size())) {
            StoredLine stored = convertRow(linesFile, row, r -> new StoredLine(r.get(0), parseInt(r.get(1)),
                    new InvoiceLine(r.get(2), parseInt(r.get(3)), parseLong(r.get(4)))));
            linesByInvoice.computeIfAbsent(stored.invoiceId(), k -> new ArrayList<>()).add(stored);
        }

        List<Invoice> result = new ArrayList<>();
        for (CsvFile.Row row : CsvFile.read(invoicesFile, HEADER.size())) {
            List<StoredLine> lines = linesByInvoice.getOrDefault(row.get(0), List.of());
            result.add(convertRow(invoicesFile, row, r -> fromRow(r, lines)));
        }
        // Dòng dịch vụ của mã hóa đơn không có trong invoices.csv bị bỏ qua và sẽ bị xóa ở lần ghi kế tiếp.
        return result;
    }

    private static Invoice fromRow(CsvFile.Row r, List<StoredLine> lines) {
        Invoice.Builder b = Invoice.builder()
                .id(r.get(0))
                .reservationId(r.get(1))
                .guestId(r.get(2))
                .roomNumber(r.get(3))
                .stayPeriod(parseDate(r.get(4)), parseDate(r.get(5)))
                .roomCharge(parseLong(r.get(6)))
                .discount(parseLong(r.get(7)))
                .taxRate(parseDouble(r.get(8)))
                .createdAt(parseDateTime(r.get(9)))
                .status(InvoiceStatus.valueOf(r.get(10).trim()));
        lines.stream()
                .sorted((a, c) -> Integer.compare(a.lineNo(), c.lineNo()))
                .forEach(l -> b.addServiceLine(l.line()));
        return b.build();
    }

    @Override
    public Optional<Invoice> findById(String id) {
        return findAll().stream().filter(i -> i.getId().equals(id)).findFirst();
    }

    @Override
    public Optional<Invoice> findByReservationId(String reservationId) {
        return findAll().stream().filter(i -> i.getReservationId().equals(reservationId)).findFirst();
    }

    @Override
    public void save(Invoice invoice) {
        List<Invoice> all = findAll();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(invoice.getId())) {
                all.set(i, invoice);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            all.add(invoice);
        }

        List<List<String>> invoiceRows = new ArrayList<>();
        List<List<String>> lineRows = new ArrayList<>();
        for (Invoice inv : all) {
            invoiceRows.add(List.of(inv.getId(), inv.getReservationId(), inv.getGuestId(), inv.getRoomNumber(),
                    inv.getCheckInDate().toString(), inv.getCheckOutDate().toString(),
                    Long.toString(inv.getRoomCharge()), Long.toString(inv.getDiscount()),
                    Double.toString(inv.getTaxRate()), inv.getCreatedAt().toString(), inv.getStatus().name()));
            List<InvoiceLine> lines = inv.getServiceLines();
            for (int n = 0; n < lines.size(); n++) {
                InvoiceLine line = lines.get(n);
                lineRows.add(List.of(inv.getId(), Integer.toString(n + 1), line.description(),
                        Integer.toString(line.quantity()), Long.toString(line.unitPrice())));
            }
        }
        // Ghi dòng dịch vụ trước: nếu ghi invoices.csv lỗi thì hóa đơn mới coi như chưa lưu,
        // các dòng của nó thành dòng mồ côi và bị bỏ qua khi đọc.
        CsvFile.write(linesFile, LINES_HEADER, lineRows);
        CsvFile.write(invoicesFile, HEADER, invoiceRows);
    }

    @Override
    public String nextId() {
        return AbstractCsvRepository.nextId("INV", findAll().stream().map(Invoice::getId).toList());
    }
}
