package etlkit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** JDBC helpers shared by database sinks. */
final class Jdbc {
    private Jdbc() {
    }

    static String createTableSql(String table, List<String> columns) {
        String cols = columns.stream().map(c -> c + " TEXT").collect(Collectors.joining(", "));
        return "CREATE TABLE IF NOT EXISTS " + table + " (" + cols + ")";
    }

    static String insertSql(String table, List<String> columns) {
        String placeholders = String.join(", ", Collections.nCopies(columns.size(), "?"));
        return "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES (" + placeholders + ")";
    }

    /**
     * Inserts all rows using a prepared statement (values are bound as parameters).
     * Commits frequently to keep transactions short and avoid lock contention on busy tables.
     */
    static void insertAll(Connection conn, String sql, List<List<Object>> rows) throws SQLException {
        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (List<Object> row : rows) {
                for (int i = 0; i < row.size(); i++) {
                    ps.setObject(i + 1, row.get(i));
                }
                ps.executeUpdate();
                conn.commit();
            }
        }
    }
}
