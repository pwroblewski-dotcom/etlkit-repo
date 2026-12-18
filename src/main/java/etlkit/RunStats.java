package etlkit;

import java.time.Duration;

public record RunStats(long written, Duration duration) {
}
