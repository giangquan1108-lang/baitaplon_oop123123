package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.util.List;

import vn.edu.hust.hotel.model.ServiceUsage;
import vn.edu.hust.hotel.repository.ServiceUsageRepository;

/**
 * Lưu các lần khách gọi dịch vụ trong file {@code service_usages.csv}.
 */
public class CsvServiceUsageRepository extends AbstractCsvRepository<ServiceUsage>
        implements ServiceUsageRepository {

    public static final String FILE_NAME = "service_usages.csv";
    private static final List<String> HEADER = List.of(
            "id", "reservation_id", "service_code", "service_name", "unit_price", "quantity", "used_at");

    public CsvServiceUsageRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(ServiceUsage u) {
        return List.of(u.id(), u.reservationId(), u.serviceCode(), u.serviceName(),
                Long.toString(u.unitPrice()), Integer.toString(u.quantity()), u.usedAt().toString());
    }

    @Override
    protected ServiceUsage fromRow(CsvFile.Row r) {
        return new ServiceUsage(r.get(0), r.get(1), r.get(2), r.get(3),
                parseLong(r.get(4)), parseInt(r.get(5)), parseDateTime(r.get(6)));
    }

    @Override
    protected String keyOf(ServiceUsage usage) {
        return usage.id();
    }

    @Override
    public List<ServiceUsage> findByReservationId(String reservationId) {
        return findAll().stream().filter(u -> u.reservationId().equals(reservationId)).toList();
    }

    @Override
    public String nextId() {
        return nextId("SU");
    }
}
