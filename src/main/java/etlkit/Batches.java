package etlkit;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Helpers shared by batching sinks. */
final class Batches {
    private static final Logger log = Logger.getLogger("etlkit");

    private Batches() {
    }

    /** Splits a record stream into consecutive batches of {@code size} records (the last one may be smaller). */
    static Stream<List<Map<String, Object>>> chunk(Stream<Map<String, Object>> records, int size) {
        List<Map<String, Object>> all = records.toList();
        return IntStream.iterate(0, i -> i < all.size(), i -> i + size)
                .mapToObj(i -> all.subList(i, Math.min(i + size, all.size())));
    }

    /** Logs a failed batch so the operator can find and replay the affected records. */
    static void logFailed(String sink, long offset, List<Map<String, Object>> batch, Exception e) {
        log.warning("%s: failed to write batch of %d records at offset %d: %s".formatted(sink, batch.size(), offset, e));
        long i = offset;
        for (Map<String, Object> r : batch) {
            log.warning("%s: failed record #%d %s".formatted(sink, i++, r));
        }
    }
}
