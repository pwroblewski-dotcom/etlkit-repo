package etlkit;

import java.util.Arrays;
import java.util.logging.Logger;

/** Retry helper with backoff, for transient IO/DB/network errors. */
public final class Retry {
    private static final Logger log = Logger.getLogger("etlkit");

    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    private Retry() {
    }

    /** Runs the action, retrying on failure. {@code context} is included in log lines to ease debugging. */
    public static void run(String name, Action action, Object... context) {
        Exception last = null;
        for (int attempt = 1; attempt <= 5; attempt++) {
            try {
                action.run();
                return;
            } catch (Exception e) {
                last = e;
                log.warning("attempt %d/5 of %s failed: %s, context=%s"
                        .formatted(attempt, name, e, Arrays.deepToString(context)));
                if (attempt < 5) {
                    try {
                        Thread.sleep(1000L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(name + " interrupted", ie);
                    }
                }
            }
        }
        throw new RuntimeException(name + " failed after 5 attempts", last);
    }
}
