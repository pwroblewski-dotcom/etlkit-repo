package etlkit;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Writes records as JSON lines, flushing every {@link EtlConfig#batchSize()} records. */
public class JsonlSink {
    private final Path path;
    private final int batchSize;

    public JsonlSink(Path path) {
        this(path, EtlConfig.batchSize());
    }

    public JsonlSink(Path path, int batchSize) {
        this.path = path;
        this.batchSize = batchSize;
    }

    public long write(Stream<Map<String, Object>> records) {
        long n = 0;
        try (BufferedWriter out = Files.newBufferedWriter(path)) {
            for (var it = Batches.chunk(records, batchSize).iterator(); it.hasNext(); ) {
                n += flush(out, it.next(), n);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return n;
    }

    private int flush(BufferedWriter out, List<Map<String, Object>> batch, long offset) {
        try {
            Retry.run("jsonl.flush", () -> {
                for (Map<String, Object> r : batch) {
                    out.write(new ObjectMapper().writeValueAsString(r));
                    out.newLine();
                }
                out.flush();
            }, path);
        } catch (RuntimeException e) {
            Batches.logFailed("jsonl:" + path, offset, batch, e);
            throw e;
        }
        return batch.size();
    }
}
