# Testing

## Test Suite Coverage

- `TextTest.kt`: Validates normalization logic for inputs, including trimming, lowercasing, and rejection of blank or oversized input.
- `TextPropertiesTest.kt`: Uses property-based testing (jqwik) to verify that `Text.normalize` is idempotent and that the `ReportFormatter` produces identical, deterministic output across multiple runs.
- Rule Verification: End-to-end tests exercise rules SK043-R01 through SK043-R07 using fixtures located in `src/test/resources/fixtures/`.
  - Each rule has dedicated positive and negative fixtures to ensure accurate detection.
  - Tests verify that `CliRunner` handles valid and invalid configurations correctly, returning the expected exit codes (0, 1, or 2).

## Execution

Run the tests using the Gradle wrapper:

```bash
./gradlew test
```

Tests are strictly deterministic: they perform no network I/O, do not depend on the system clock, and verify observable outcomes through return values and exception states.