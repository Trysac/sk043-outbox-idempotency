# Security & Threat Model

## Defended

- **Resource Exhaustion**: The scanner enforces strict limits to prevent memory or disk exhaustion when analyzing large trees: `MAX_FILE_SIZE_BYTES` (1,048,576), `MAX_DIRECTORY_DEPTH` (32), and `MAX_FILES_SCANNED` (5,000).
- **Injection/Execution**: Analyzed repositories are processed strictly as UTF-8 text. No external tools, build scripts, reflection, or network calls are invoked. The analysis engine does not execute the analyzed source code.
- **Diagnostic Information**: The `OutboxIdempotencyException` mechanism automatically truncates all error messages to a maximum of 200 characters to prevent log injection or uncontrolled output size.

## Not defended

- General-purpose vulnerability scanning: This utility is not a substitute for comprehensive SAST tools and does not detect vulnerabilities unrelated to the specified messaging reliability rules.