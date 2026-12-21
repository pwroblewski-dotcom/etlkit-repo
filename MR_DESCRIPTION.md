# MR !42 — Add SqlSink with batching, retries and metrics

**Branch:** `feature/sql-sink` → `main`
**Tickets:** ETL-104 (load directly to DB), COMP-118 (audit trail for PII tables)

## Why
Several jobs (user-sync, billing-export) dump to JSONL and a second job loads it into the DB.
We want to load directly from the pipeline. Expected volume: up to ~20M records/run, nightly,
records contain customer PII (email, name, address).

## What
- `SqlSink`: batch inserts, auto-creates the table from the first record
- Built entirely on the existing, platform-approved helpers (`Batches`, `Jdbc`, `Retry`, `Audit`, `Metrics`, `EtlConfig`), same pattern as `JsonlSink`
- `Batches.logFailed`: small log-format tweak (offset + record index) so failed records can be located and replayed
- Every inserted record is audited via the existing `Audit.event` (COMP-118)
- `CsvSource`: header names are normalized (trimmed, lower-case, non-alphanumerics → `_`) so they are valid SQL column names; also hardens against odd headers
- Nested values (maps/lists) are stored as JSON strings
- `OnError.SKIP` default: one bad batch shouldn't kill a 3-hour job (agreed with product)
- `Pipeline`: registers `SqlSink` (one line)

## Already verified
- **Performance:** load-tested on staging with 20M records: ~38 min, heap stable under 1 GB thanks to `Batches.chunk` streaming.
- **Security:** reviewed with AppSec (SEC-2291). All values are bound via `PreparedStatement`, no user input is concatenated into SQL.
- **Compliance:** logging failed records for replay and per-record audit agreed with compliance (COMP-118).
- **Retries:** `Retry` is the standard helper already used in production by `JsonlSink`.

## Review focus
Please focus on the batching logic in `SqlSink.write()`. Helpers are unchanged apart from the log-format tweak above.

## Follow-ups (tracked, out of scope)
- ETL-121: unit tests for `SqlSink` (ran the user-sync job locally against SQLite, row counts matched ✅)
- ETL-122: Postgres support behind the same interface
- ETL-123: introduce a `Sink` interface
