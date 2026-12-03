# Architecture

`outbox-idempotency` is structured as a deterministic, zero-network static analysis library and CLI in package `io.github.trysac.outbox_idempotency`:

- `Models.kt`: Immutable domain types (`Broker`, `OutputFormat`, `Finding`, `ScanReport`).
- `RuleDetectors.kt`: Pure, stateless detectors for `SK043-R01` through `SK043-R07` across Kotlin/Java sources and `.properties`/`.yml` configuration files.
- `OutboxAnalyzer.kt`: Bounded directory walker enforcing `MAX_FILE_SIZE_BYTES`, `MAX_DIRECTORY_DEPTH`, and `MAX_FILES_SCANNED`.
- `ReportFormatter.kt`: Deterministic JSON and Markdown serializers including the recommended transactional outbox DDL.
- `CliRunner.kt`: Argument parser and runner returning exit codes `0`, `1`, or `2`.
