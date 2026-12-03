package io.github.trysac.outbox_idempotency

/** Supported message broker profiles. */
public enum class Broker(
    /** CLI identifier for the broker. */
    public val cliName: String,
) {
    /** Apache Kafka broker profile. */
    KAFKA("kafka"),

    /** RabbitMQ broker profile. */
    RABBIT("rabbit"),

    /** Generic message broker profile. */
    GENERIC("generic"),
    ;

    /** Companion parser for [Broker]. */
    public companion object {
        /** Parses a [Broker] from its CLI string representation. */
        public fun fromCli(value: String): Broker {
            val normalized = Text.normalize(value)
            return entries.firstOrNull { it.cliName == normalized }
                ?: throw OutboxIdempotencyException(
                    code = "INVALID_BROKER",
                    message = "Unsupported broker: $normalized",
                )
        }
    }
}

/** Supported report output formats. */
public enum class OutputFormat(
    /** CLI identifier for the output format. */
    public val cliName: String,
) {
    /** JSON output format. */
    JSON("json"),

    /** Markdown output format. */
    MD("md"),
    ;

    /** Companion parser for [OutputFormat]. */
    public companion object {
        /** Parses an [OutputFormat] from its CLI string representation. */
        public fun fromCli(value: String): OutputFormat {
            val normalized = Text.normalize(value)
            return entries.firstOrNull { it.cliName == normalized }
                ?: throw OutboxIdempotencyException(
                    code = "INVALID_FORMAT",
                    message = "Unsupported format: $normalized",
                )
        }
    }
}

/**
 * Single static analysis finding produced by an outbox-idempotency rule.
 *
 * @property ruleId Stable rule identifier (`SK043-R01` through `SK043-R07`).
 * @property severity Severity label (`error`).
 * @property file Relative POSIX path of the inspected file.
 * @property line 1-based line number of the finding.
 * @property message Human-readable explanation and remediation hint.
 */
public data class Finding(
    public val ruleId: String,
    public val severity: String,
    public val file: String,
    public val line: Int,
    public val message: String,
) : Comparable<Finding> {
    override fun compareTo(other: Finding): Int =
        compareValuesBy(
            this,
            other,
            Finding::file,
            Finding::line,
            Finding::ruleId,
            Finding::message,
        )
}

/**
 * Complete scan result across a target path.
 *
 * @property broker Broker profile used during scanning.
 * @property findings Deterministically sorted list of findings.
 * @property suggestedOutboxSql Recommended SQL schema for the transactional outbox.
 */
public data class ScanReport(
    public val broker: Broker,
    public val findings: List<Finding>,
    public val suggestedOutboxSql: String = DEFAULT_OUTBOX_SQL,
) {
    /** Companion constants for [ScanReport]. */
    public companion object {
        /** Recommended SQL DDL for the transactional outbox and consumer inbox tables. */
        public const val DEFAULT_OUTBOX_SQL: String =
            "CREATE TABLE outbox_event (" +
                "id UUID PRIMARY KEY, aggregate_type VARCHAR(128) NOT NULL, " +
                "aggregate_id VARCHAR(128) NOT NULL, event_type VARCHAR(128) NOT NULL, " +
                "payload JSONB NOT NULL, created_at TIMESTAMPTZ NOT NULL, " +
                "published_at TIMESTAMPTZ NULL);"
    }
}
