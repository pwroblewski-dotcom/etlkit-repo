package etlkit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

public class JsonlSource {
    private static final TypeReference<Map<String, Object>> RECORD = new TypeReference<>() {
    };

    private final Path path;

    public JsonlSource(Path path) {
        this.path = path;
    }

    public Stream<Map<String, Object>> open() {
        try {
            return Files.lines(path)
                    .map(String::strip)
                    .filter(line -> !line.isEmpty())
                    .map(JsonlSource::parse);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Object> parse(String line) {
        try {
            return new ObjectMapper().readValue(line, RECORD);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }
}
