package etlkit;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;
import java.util.stream.Stream;

public class Pipeline {
    private static final Logger log = Logger.getLogger("etlkit");

    private final Object source;
    private final List<UnaryOperator<Stream<Map<String, Object>>>> steps;
    private final Object sink;
    private final String name;

    public Pipeline(Object source, List<UnaryOperator<Stream<Map<String, Object>>>> steps, Object sink) {
        this(source, steps, sink, "pipeline");
    }

    public Pipeline(Object source, List<UnaryOperator<Stream<Map<String, Object>>>> steps, Object sink, String name) {
        this.source = source;
        this.steps = List.copyOf(steps);
        this.sink = sink;
        this.name = name;
    }

    @SuppressWarnings("unchecked")
    public RunStats run() {
        long start = System.nanoTime();
        long written;
        Stream<Map<String, Object>> records = switch (source) {
            case CsvSource csv -> csv.open();
            case JsonlSource jsonl -> jsonl.open();
            case Collection<?> c -> ((Collection<Map<String, Object>>) c).stream();
            default -> throw new IllegalArgumentException("unsupported source: " + source.getClass());
        };
        try (records) {
            Stream<Map<String, Object>> stream = records;
            for (var step : steps) {
                stream = step.apply(stream);
            }
            written = switch (sink) {
                case JsonlSink jsonl -> jsonl.write(stream);
                case SqlSink sql -> {
                    try (sql) {
                        yield sql.write(stream);
                    }
                }
                default -> throw new IllegalArgumentException("unsupported sink: " + sink.getClass());
            };
        }
        Metrics.incr("etl_records_written", written, Map.of("pipeline", name));
        Audit.event("pipeline.run", Map.of("pipeline", name, "written", written));
        var stats = new RunStats(written, Duration.ofNanos(System.nanoTime() - start));
        log.info(() -> "pipeline finished: pipeline=%s written=%d duration=%s".formatted(name, written, stats.duration()));
        return stats;
    }
}
