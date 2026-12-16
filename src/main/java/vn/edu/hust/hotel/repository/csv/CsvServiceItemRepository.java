package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.ServiceCategory;
import vn.edu.hust.hotel.model.ServiceItem;
import vn.edu.hust.hotel.repository.ServiceItemRepository;

/**
 * Lưu danh mục dịch vụ trong file {@code services.csv}.
 */
public class CsvServiceItemRepository extends AbstractCsvRepository<ServiceItem> implements ServiceItemRepository {

    public static final String FILE_NAME = "services.csv";
    private static final List<String> HEADER = List.of("code", "name", "category", "unit_price", "active");

    public CsvServiceItemRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(ServiceItem s) {
        return List.of(s.getCode(), s.getName(), s.getCategory().name(),
                Long.toString(s.getUnitPrice()), Boolean.toString(s.isActive()));
    }

    @Override
    protected ServiceItem fromRow(CsvFile.Row r) {
        return new ServiceItem(r.get(0), r.get(1), ServiceCategory.valueOf(r.get(2).trim()),
                parseLong(r.get(3)), parseBoolean(r.get(4)));
    }

    @Override
    protected String keyOf(ServiceItem item) {
        return item.getCode();
    }

    @Override
    public Optional<ServiceItem> findByCode(String code) {
        return findByKey(code);
    }
}
