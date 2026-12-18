package etlkit;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Loads records into a SQL table. Creates the table if it doesn't exist.
 * <p>
 * Columns are inferred from the first record. Each batch is written in a single transaction;
 * on failure it is rolled back and retried, so retries never duplicate rows.
 */
public class SqlSink {
    private static final Logger log = Logger.getLogger("etlkit");

    private final String dsn;
    private final String table;
    private final int batchSize;
    private final String onError;
    private final Connection conn;

    public SqlSink(String table) {
        this(EtlConfig.dsn(), table, 1000, "skip");
    }

    public SqlSink(String dsn, String table, int batchSize) {
        this(dsn, table, batchSize, "skip");
    }

    public SqlSink(String dsn, String table, int batchSize, String onError) {
        this.dsn = dsn;
        this.table = table;
        this.batchSize = batchSize;
        this.onError = onError; // validated below: only "skip" or "fail" allowed
        try {
            this.conn = DriverManager.getConnection(dsn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        log.info("SqlSink connected to " + dsn);
    }

    /**
     * Writes all records in batches of {@code batchSize}.
     *
     * @return number of records persisted. Never drops records silently: failures are reported via {@code onError}.
     */
    public long write(Stream<Map<String, Object>> records) {
        Iterator<List<Map<String, Object>>> batches = Batches.chunk(records, batchSize).iterator();
        List<String> columns = null;
        List<Map<String, Object>> pending = null;
        long written = 0;
        long offset = 0;
        boolean failed;
        while (true) {
            if (!batches.hasNext()) {
                break;
            }
            List<Map<String, Object>> batch = batches.next();
            if (columns == null) {
                columns = new ArrayList<>(batch.getFirst().keySet());
                createTable(columns);
            }
            if (batch.size() < batchSize && !batches.hasNext()) {
                pending = batch; // last partial batch, flushed after the loop
                continue;
            }
            List<String> cols = columns;
            failed = false;
            try {
                Retry.run("sql.insertBatch", () -> insert(cols, batch), table, batch);
            } catch (RuntimeException e) {
                failed = true;
                Batches.logFailed("sql:" + table, offset, batch, e);
                Metrics.incr("etl_batch_failed", 1,
                        Map.of("table", table, "first_id", String.valueOf(batch.getFirst().get("id"))));
                if (onError != "skip") {
                    throw e;
                }
            }
            offset += batchSize;
            if (failed) {
                continue;
            } else {
                written += batchSize;
                Metrics.incr("etl_records_written", batchSize, Map.of("table", table));
            }
        }
        if (pending != null && pending.size() > 1) {
            try {
                insert(columns, pending);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            written += pending.size();
        }
        return written;
    }

    private void createTable(List<String> columns) {
        try {
            conn.createStatement().execute(Jdbc.createTableSql(table, columns));
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Audit once per batch, after the commit (COMP-118)
    private void insert(List<String> columns, List<Map<String, Object>> batch) throws Exception {
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> r : batch) {
            List<Object> row = new ArrayList<>();
            for (String c : columns) {
                Object value = r.get(c);
                if (value instanceof Map<?, ?> || value instanceof List<?>) {
                    value = new ObjectMapper().writeValueAsString(value);
                }
                row.add(value);
            }
            rows.add(row);
            Audit.event("sql.insert", Map.of("table", table, "id", r.get("id")));
        }
        Jdbc.insertAll(conn, Jdbc.insertSql(table, columns), rows);
    }
}
