package io.github.trysac.outbox_idempotency

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import net.jqwik.api.constraints.AlphaChars
import net.jqwik.api.constraints.StringLength
import org.junit.jupiter.api.Assertions.assertEquals

/** Property-based tests for deterministic normalization and report formatting. */
class TextPropertiesTest {
    @Property
    fun normalizeIsIdempotent(
        @ForAll @AlphaChars @StringLength(min = 1, max = 64) value: String,
    ) {
        val once = Text.normalize(value)
        val twice = Text.normalize(once)
        assertEquals(once, twice)
    }

    @Property
    fun reportFormatterIsDeterministicAcrossRuns(
        @ForAll @AlphaChars @StringLength(min = 1, max = 32) message: String,
    ) {
        val finding =
            Finding(
                ruleId = "SK043-R01",
                severity = "error",
                file = "Service.kt",
                line = 10,
                message = message,
            )
        val report = ScanReport(broker = Broker.KAFKA, findings = listOf(finding))
        val json1 = ReportFormatter.format(report, OutputFormat.JSON)
        val json2 = ReportFormatter.format(report, OutputFormat.JSON)
        val md1 = ReportFormatter.format(report, OutputFormat.MD)
        val md2 = ReportFormatter.format(report, OutputFormat.MD)
        assertEquals(json1, json2)
        assertEquals(md1, md2)
    }
}
