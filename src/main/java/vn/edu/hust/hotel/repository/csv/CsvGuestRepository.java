package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Guest;
import vn.edu.hust.hotel.repository.GuestRepository;

/**
 * Lưu hồ sơ khách trong file {@code guests.csv}.
 */
public class CsvGuestRepository extends AbstractCsvRepository<Guest> implements GuestRepository {

    public static final String FILE_NAME = "guests.csv";
    private static final List<String> HEADER =
            List.of("id", "full_name", "id_number", "phone", "email", "nationality");

    public CsvGuestRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(Guest g) {
        return List.of(g.getId(), nz(g.getFullName()), nz(g.getIdNumber()), nz(g.getPhone()),
                nz(g.getEmail()), nz(g.getNationality()));
    }

    @Override
    protected Guest fromRow(CsvFile.Row r) {
        return new Guest(r.get(0), r.get(1), r.get(2), r.get(3), r.get(4), r.get(5));
    }

    @Override
    protected String keyOf(Guest guest) {
        return guest.getId();
    }

    @Override
    public Optional<Guest> findById(String id) {
        return findByKey(id);
    }

    @Override
    public String nextId() {
        return nextId("G");
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }
}
