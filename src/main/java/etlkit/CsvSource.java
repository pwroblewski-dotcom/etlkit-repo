package etlkit;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Minimal CSV reader: first line is the header, no quoting support. All values are strings. */
public class CsvSource {
    private final Path path;
    private final String delimiter;

    public CsvSource(Path path) {
        this(path, ",");
    }

    public CsvSource(Path path, String delimiter) {
        this.path = path;
        this.delimiter = Pattern.quote(delimiter);
    }

    public Stream<Map<String, Object>> open() {
        try {
            BufferedReader reader = Files.newBufferedReader(path);
            String headerLine = reader.readLine();
            if (headerLine == null) {
                reader.close();
                return Stream.empty();
            }
            // Normalize headers so they are valid SQL column names (SqlSink)
            String[] header = Arrays.stream(headerLine.split(delimiter, -1))
                    .map(h -> h.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_"))
                    .toArray(String[]::new);
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .map(line -> toRecord(header, line.split(delimiter, -1)))
                    .onClose(() -> close(reader));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Object> toRecord(String[] header, String[] values) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < header.length; i++) {
            row.put(header[i], i < values.length ? values[i] : null);
        }
        return row;
    }

    private static void close(BufferedReader reader) {
        try {
            reader.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
