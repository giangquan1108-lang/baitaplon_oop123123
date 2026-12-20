package vn.edu.hust.hotel.repository.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.DataAccessException;
import vn.edu.hust.hotel.model.DeluxeRoom;
import vn.edu.hust.hotel.model.Reservation;
import vn.edu.hust.hotel.model.ReservationStatus;
import vn.edu.hust.hotel.model.Room;
import vn.edu.hust.hotel.model.RoomFactory;
import vn.edu.hust.hotel.model.RoomType;
import vn.edu.hust.hotel.model.StandardRoom;
import vn.edu.hust.hotel.model.SuiteRoom;

class RoomReservationCsvTest {

    private static final LocalDateTime AT = LocalDateTime.of(2026, 12, 14, 9, 0, 30);

    @TempDir
    Path dataDir;

    @Test
    void roomsAreReloadedAsTheRightSubclass() {
        CsvRoomRepository repo = new CsvRoomRepository(dataDir);
        repo.save(RoomFactory.createRoom(RoomType.STANDARD, "101", 500_000, true));
        repo.save(RoomFactory.createRoom(RoomType.DELUXE, "201", 800_000, false));
        repo.save(RoomFactory.createRoom(RoomType.SUITE, "301", 1_500_000, true));
        repo.save(RoomFactory.createRoom(RoomType.DELUXE, "101", 650_000, true));

        List<Room> rooms = new CsvRoomRepository(dataDir).findAll();

        assertEquals(3, rooms.size());
        assertInstanceOf(DeluxeRoom.class, rooms.get(0));
        assertEquals(650_000, rooms.get(0).getBasePrice());
        assertInstanceOf(DeluxeRoom.class, rooms.get(1));
        assertInstanceOf(SuiteRoom.class, rooms.get(2));
        assertEquals(RoomFactory.createRoom(RoomType.DELUXE, "201", 800_000, false),
                new CsvRoomRepository(dataDir).findByNumber("201").orElseThrow());
    }

    @Test
    void reservationsSurviveReloadInEveryState() {
        Room room = RoomFactory.createRoom(RoomType.STANDARD, "101", 500_000, true);
        Reservation booked = Reservation.book("R0001", "G0001", room,
                LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 17), 2, AT);
        Reservation done = Reservation.book("R0002", "G0002", room,
                LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 19), 1, AT);
        done.checkIn(LocalDateTime.of(2026, 12, 17, 14, 5));
        done.checkOut(LocalDateTime.of(2026, 12, 19, 11, 30), 1_000_000);
        CsvReservationRepository repo = new CsvReservationRepository(dataDir);
        repo.save(booked);
        repo.save(done);

        CsvReservationRepository reloaded = new CsvReservationRepository(dataDir);
        Reservation loadedBooked = reloaded.findById("R0001").orElseThrow();

        assertEquals(booked, loadedBooked);
        assertNull(loadedBooked.getCheckedInAt());
        assertEquals(done, reloaded.findById("R0002").orElseThrow());
        assertEquals(ReservationStatus.CHECKED_OUT, reloaded.findById("R0002").orElseThrow().getStatus());
        assertEquals(2, reloaded.findByRoomNumber("101").size());
        assertTrue(reloaded.findByRoomNumber("999").isEmpty());
        assertEquals("R0003", reloaded.nextId());
    }

    @Test
    void inconsistentReservationRowIsReportedWithLine() throws IOException {
        Files.writeString(dataDir.resolve(CsvReservationRepository.FILE_NAME),
                "id,guest_id,room_number,room_type,booked_base_price,check_in,check_out,guests,created_at,status,"
                        + "checked_in_at,checked_out_at,room_charge\n"
                        + "R0001,G0001,101,STANDARD,500000,2026-12-15,2026-12-17,2,2026-12-14T09:00,CHECKED_IN,,,0\n",
                StandardCharsets.UTF_8);

        DataAccessException e = assertThrows(DataAccessException.class,
                () -> new CsvReservationRepository(dataDir).findAll());
        assertTrue(e.getMessage().contains("reservations.csv dòng 2"), e.getMessage());
    }

    @Test
    void unknownRoomTypeIsReported() throws IOException {
        Files.writeString(dataDir.resolve(CsvRoomRepository.FILE_NAME),
                "number,type,base_price,active\n101,PENTHOUSE,500000,true\n", StandardCharsets.UTF_8);

        assertThrows(DataAccessException.class, () -> new CsvRoomRepository(dataDir).findAll());
    }

    @Test
    void sampleRoomsCoverAllTypes() {
        List<Room> rooms = new CsvRoomRepository(Path.of("data")).findAll();

        assertTrue(rooms.size() >= 9, "Cần ít nhất 9 phòng mẫu, đang có " + rooms.size());
        assertTrue(rooms.stream().anyMatch(r -> r instanceof StandardRoom));
        assertTrue(rooms.stream().anyMatch(r -> r instanceof DeluxeRoom));
        assertTrue(rooms.stream().anyMatch(r -> r instanceof SuiteRoom));
        assertEquals(rooms.size(), rooms.stream().map(Room::getNumber).distinct().count());
        assertTrue(new CsvReservationRepository(Path.of("data")).findAll().isEmpty());
    }
}
