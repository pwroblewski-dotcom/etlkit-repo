package etlkit;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.TreeMap;

/** Lightweight in-process metrics, scraped by the job runner after the run. */
public final class Metrics {
    static final Map<String, Long> COUNTERS = new ConcurrentHashMap<>();

    private Metrics() {
    }

    public static void incr(String name, long value, Map<String, ?> labels) {
        StringBuilder key = new StringBuilder(name);
        new TreeMap<>(labels).forEach((k, v) -> key.append(',').append(k).append('=').append(v));
        COUNTERS.merge(key.toString(), value, Long::sum);
    }

    public static Map<String, Long> snapshot() {
        return new HashMap<>(COUNTERS);
    }
}
