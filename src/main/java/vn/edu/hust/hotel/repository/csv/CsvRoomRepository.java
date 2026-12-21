package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomFactory;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.repository.RoomRepository;

/**
 * Lưu danh sách phòng trong file {@code rooms.csv}. Đối tượng phòng được dựng lại qua {@link RoomFactory}
 * theo cột loại phòng.
 */
public class CsvRoomRepository extends AbstractCsvRepository<Room> implements RoomRepository {

    public static final String FILE_NAME = "rooms.csv";
    private static final List<String> HEADER = List.of("number", "type", "base_price", "active");

    public CsvRoomRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(Room room) {
        return List.of(room.getNumber(), room.getType().name(), Long.toString(room.getBasePrice()),
                Boolean.toString(room.isActive()));
    }

    @Override
    protected Room fromRow(CsvFile.Row r) {
        return RoomFactory.createRoom(RoomType.valueOf(r.get(1).trim()), r.get(0), parseLong(r.get(2)),
                parseBoolean(r.get(3)));
    }

    @Override
    protected String keyOf(Room room) {
        return room.getNumber();
    }

    @Override
    public Optional<Room> findByNumber(String number) {
        return findByKey(number);
    }
}
