package vn.edu.hust.hotel.repository.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.edu.hust.hotel.exception.DataAccessException;

class CsvFileTest {

    @TempDir
    Path tempDir;

    @Test
    void writesAndReadsBackSpecialValues() {
        Path file = tempDir.resolve("x.csv");
        List<String> tricky = List.of("Nguyễn Văn \"Tí\"", "Hà Nội, Việt Nam", "dòng 1\ndòng 2", "", " có cách ");

        CsvFile.write(file, List.of("a", "b", "c", "d", "e"), List.of(tricky, List.of("1", "2", "3", "4", "5")));
        List<CsvFile.Row> rows = CsvFile.read(file, 5);

        assertEquals(2, rows.size());
        assertEquals(tricky, rows.get(0).values());
        assertEquals(List.of("1", "2", "3", "4", "5"), rows.get(1).values());
    }

    @Test
    void missingFileIsEmpty() {
        assertTrue(CsvFile.read(tempDir.resolve("khong-co.csv"), 3).isEmpty());
    }

    @Test
    void handlesBomCrlfAndBlankLines() throws IOException {
        Path file = tempDir.resolve("y.csv");
        Files.writeString(file, "\uFEFFa,b\r\n1,2\r\n\r\n3,\"4\"\r\n", StandardCharsets.UTF_8);

        List<CsvFile.Row> rows = CsvFile.read(file, 2);

        assertEquals(List.of("1", "2"), rows.get(0).values());
        assertEquals(List.of("3", "4"), rows.get(1).values());
        assertEquals(4, rows.get(1).lineNumber());
    }

    @Test
    void wrongColumnCountReportsLine() throws IOException {
        Path file = tempDir.resolve("z.csv");
        Files.writeString(file, "a,b\n1,2\n3\n", StandardCharsets.UTF_8);

        DataAccessException e = assertThrows(DataAccessException.class, () -> CsvFile.read(file, 2));
        assertTrue(e.getMessage().contains("dòng 3"), e.getMessage());
    }

    @Test
    void unclosedQuoteIsAnError() throws IOException {
        Path file = tempDir.resolve("q.csv");
        Files.writeString(file, "a,b\n1,\"2\n", StandardCharsets.UTF_8);

        assertThrows(DataAccessException.class, () -> CsvFile.read(file, 2));
    }

    @Test
    void nextIdContinuesFromHighestNumber() {
        assertEquals("G0001", AbstractCsvRepository.nextId("G", List.of()));
        assertEquals("G0013", AbstractCsvRepository.nextId("G", List.of("G0002", "G0012", "X0099", "Gabc")));
    }
}
