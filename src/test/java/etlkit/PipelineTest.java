package etlkit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PipelineTest {

    @Test
    void csvToJsonl(@TempDir Path dir) throws Exception {
        Path src = dir.resolve("in.csv");
        Path out = dir.resolve("out.jsonl");
        Files.writeString(src, "id,mail,active\n1,a@x.io,1\n2,b@x.io,0\n");

        RunStats stats = new Pipeline(
                new CsvSource(src),
                List.of(Transforms.rename(Map.of("mail", "email")),
                        Transforms.filter(r -> "1".equals(r.get("active")))),
                new JsonlSink(out)
        ).run();

        assertEquals(1, stats.written());
        Map<?, ?> first = new ObjectMapper().readValue(Files.readAllLines(out).getFirst(), Map.class);
        assertEquals("a@x.io", first.get("email"));
    }
}
