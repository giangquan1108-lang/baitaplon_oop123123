package vn.edu.hust.hotel.repository.csv;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import vn.edu.hust.hotel.model.Role;
import vn.edu.hust.hotel.model.User;
import vn.edu.hust.hotel.repository.UserRepository;

/**
 * Lưu tài khoản trong file {@code users.csv}.
 */
public class CsvUserRepository extends AbstractCsvRepository<User> implements UserRepository {

    public static final String FILE_NAME = "users.csv";
    private static final List<String> HEADER =
            List.of("username", "full_name", "role", "salt", "password_hash", "active");

    public CsvUserRepository(Path dataDir) {
        super(dataDir.resolve(FILE_NAME), HEADER);
    }

    @Override
    protected List<String> toRow(User u) {
        return List.of(u.getUsername(), u.getFullName(), u.getRole().name(), u.getSalt(), u.getPasswordHash(),
                Boolean.toString(u.isActive()));
    }

    @Override
    protected User fromRow(CsvFile.Row r) {
        return new User(r.get(0), r.get(1), Role.valueOf(r.get(2).trim()), r.get(3), r.get(4), parseBoolean(r.get(5)));
    }

    @Override
    protected String keyOf(User user) {
        return user.getUsername();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return findByKey(username);
    }
}
