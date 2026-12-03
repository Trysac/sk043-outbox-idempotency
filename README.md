# outbox-idempotency

Teams publishing and consuming events using brokers like Kafka or RabbitMQ often encounter issues with double-sending, lost messages, and unmanaged retries. This tool provides static analysis for Kotlin/Java source code and configuration files to ensure adherence to messaging reliability patterns including the transactional outbox, idempotent consumers, retries, DLQ routing, and safe offset commits.

## Install

The utility is built and tested using the Gradle wrapper:

```bash
./gradlew build test
```

## Usage

Analyze a project directory directly from the JVM:

```kotlin
import io.github.trysac.outbox_idempotency.CliRunner

fun main() {
    val args = arrayOf("check", "./src", "--broker", "kafka", "--format", "json")
    val result = CliRunner.run(args)
    println(result.stdout)
}
```

## Exit codes

- `0`: Success (No messaging reliability issues detected).
- `1`: Findings reported (Messaging reliability issues detected).
- `2`: Usage error (Invalid arguments, missing paths, or configuration errors).

## Public API Summary

- `CliRunner`: CLI argument parsing and process execution.
- `OutboxAnalyzer`: Filesystem scanner that enforces safety limits.
- `RuleDetectors`: Detection logic for messaging rules SK043-R01 through SK043-R07.
- `ReportFormatter`: Generates deterministic JSON or Markdown reports.

## Why not rely on general-purpose linters?

General linters lack the specific domain logic to verify transactional outbox implementation details, such as the relationship between database writes and broker sends, or the nuances of Kafka producer idempotent configurations.

See [docs/SECURITY.md](docs/SECURITY.md) for the threat model.