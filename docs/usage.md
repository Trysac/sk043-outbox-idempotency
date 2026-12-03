# Usage Guide

## Command Syntax

```text
outbox-idempotency check <path> [--broker kafka|rabbit|generic] [--format json|md]
```

## Flags

- `<path>`: File or directory to inspect. Supported file extensions: `.kt`, `.java`, `.properties`, `.yml`, `.yaml`.
- `--broker kafka|rabbit|generic`: Target broker profile (defaults to `kafka`).
- `--format json|md`: Output report format (`json` by default, or `md` for Markdown).

## Programmatic Usage

```kotlin
import io.github.trysac.outbox_idempotency.CliRunner

val result = CliRunner.run(arrayOf("check", "src/main", "--broker", "kafka", "--format", "md"))
println(result.stdout)
```

## Exit Codes

- `0`: Scan completed with zero findings.
- `1`: Scan completed with one or more findings.
- `2`: Invalid CLI arguments, missing target path, or safety limit exceeded.
