package etlkit;

import java.util.Objects;

/** Shared defaults for etlkit components. Can be overridden per deployment via environment. */
public final class EtlConfig {
    private EtlConfig() {
    }

    public static int batchSize() {
        return Integer.parseInt(Objects.requireNonNullElse(System.getenv("ETL_BATCH_SIZE"), "1000"));
    }

    public static int fetchSize() {
        return Integer.parseInt(Objects.requireNonNullElse(System.getenv("ETL_FETCH_SIZE"), "1000"));
    }

    public static String auditUrl() {
        return System.getenv("ETL_AUDIT_URL");
    }

    public static String dsn() {
        return Objects.requireNonNullElse(System.getenv("ETL_DB_DSN"), "jdbc:sqlite:etl.db");
    }
}
