package etlkit;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

public class JsonlSink {
    private final Path path;

    public JsonlSink(Path path) {
        this.path = path;
    }

    public long write(Stream<Map<String, Object>> records) {
        long n = 0;
        try (BufferedWriter out = Files.newBufferedWriter(path)) {
            for (var it = records.iterator(); it.hasNext(); ) {
                ObjectMapper mapper = new ObjectMapper();
                out.write(mapper.writeValueAsString(it.next()));
                out.newLine();
                n++;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return n;
    }
}
