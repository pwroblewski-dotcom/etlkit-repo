# etlkit

Tiny streaming ETL helper library used by internal jobs.

```java
new Pipeline(
        new CsvSource(Path.of("users.csv")),
        List.of(Transforms.rename(Map.of("mail", "email")),
                Transforms.filter(r -> "1".equals(r.get("active")))),
        new JsonlSink(Path.of("out.jsonl"))
).run();
```

## Design principles
- **Streaming**: records are plain `Map<String, Object>`s flowing through a `java.util.stream.Stream`; memory must stay O(1) in input size.
- **Composable**: a step is `UnaryOperator<Stream<Map<String, Object>>>`.
- **Observable**: `Pipeline.run()` returns `RunStats`; the library logs via `java.util.logging.Logger.getLogger("etlkit")` and never configures handlers.
- **No global state**, no env-var reading inside the library — config is passed explicitly.

## Requirements
Java 25, Maven 3.9+.

## Run tests
```
mvn test
```
