package etlkit;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** Composable streaming steps. Each factory returns a lazy stream transformation. */
public final class Transforms {
    private Transforms() {
    }

    public static UnaryOperator<Stream<Map<String, Object>>> map(UnaryOperator<Map<String, Object>> fn) {
        return records -> records.map(fn);
    }

    public static UnaryOperator<Stream<Map<String, Object>>> filter(Predicate<Map<String, Object>> pred) {
        return records -> records.filter(pred);
    }

    public static UnaryOperator<Stream<Map<String, Object>>> rename(Map<String, String> mapping) {
        return records -> records.map(r -> {
            Map<String, Object> out = new LinkedHashMap<>();
            r.forEach((k, v) -> out.put(mapping.getOrDefault(k, k), v));
            return out;
        });
    }

    public static UnaryOperator<Stream<Map<String, Object>>> select(String... fields) {
        return records -> records.map(r -> {
            Map<String, Object> out = new LinkedHashMap<>();
            for (String f : fields) {
                out.put(f, r.get(f));
            }
            return out;
        });
    }
}
