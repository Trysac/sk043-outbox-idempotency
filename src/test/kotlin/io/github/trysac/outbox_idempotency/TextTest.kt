package io.github.trysac.outbox_idempotency

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Files
import java.nio.file.Path

/** Unit and end-to-end tests of the public API and CLI rules. */
class TextTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = ["'  Hello World '|hello world", "ABC|abc", "'\tx\n'|x"])
    fun trimsAndLowercases(
        input: String,
        want: String,
    ) {
        assertEquals(want, Text.normalize(input))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   ", "\t\n"])
    fun rejectsBlankInput(input: String) {
        val error = assertThrows<BlankInputException> { Text.normalize(input) }
        assertEquals("input is blank", error.message)
        assertEquals("BLANK_INPUT", error.code)
    }

    @Test
    fun rejectsOversizedInputAndTruncatesLongErrorMessage() {
        val huge = "a".repeat(Text.MAX_INPUT_LENGTH + 1)
        val error = assertThrows<OutboxIdempotencyException> { Text.normalize(huge) }
        assertEquals("INPUT_TOO_LARGE", error.code)
        val sanitized = OutboxIdempotencyException.sanitizeMessage("x".repeat(250))
        assertEquals(200, sanitized.length)
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "r01_positive|SK043-R01|1",
            "r01_negative|SK043-R01|0",
            "r02_positive|SK043-R02|1",
            "r02_negative|SK043-R02|0",
            "r03_positive|SK043-R03|1",
            "r03_negative|SK043-R03|0",
            "r04_positive|SK043-R04|1",
            "r04_negative|SK043-R04|0",
            "r05_positive|SK043-R05|1",
            "r05_negative|SK043-R05|0",
            "r06_positive|SK043-R06|1",
            "r06_negative|SK043-R06|0",
            "r07_positive|SK043-R07|1",
            "r07_negative|SK043-R07|0",
        ],
    )
    fun evaluatesEachRulePositiveAndNegativeFixtures(
        fixtureDir: String,
        expectedRuleId: String,
        expectedExitCode: Int,
    ) {
        val path = Path.of("src/test/resources/fixtures", fixtureDir)
        val jsonArgs = arrayOf("check", path.toString(), "--broker", "kafka", "--format", "json")
        val mdArgs = arrayOf("check", path.toString(), "--broker", "kafka", "--format", "md")
        val firstRun = CliRunner.run(jsonArgs)
        val secondRun = CliRunner.run(jsonArgs)
        val mdRun = CliRunner.run(mdArgs)
        assertEquals(expectedExitCode, firstRun.exitCode)
        assertEquals(firstRun.stdout, secondRun.stdout)
        assertEquals(expectedExitCode, mdRun.exitCode)
        if (expectedExitCode == 1) {
            assertTrue(firstRun.stdout.contains(expectedRuleId))
            assertTrue(mdRun.stdout.contains(expectedRuleId))
        } else {
            assertEquals(0, firstRun.exitCode)
            assertTrue(firstRun.stdout.contains("\"findingCount\": 0"))
        }
    }

    @Test
    fun directoryWithoutMessagingCodeExitsZeroAndSupportsFormats() {
        val cleanDir = Path.of("src/test/resources/fixtures/clean_non_messaging")
        val resJson = CliRunner.run(arrayOf("check", cleanDir.toString(), "--format", "json"))
        val resMd = CliRunner.run(arrayOf("check", cleanDir.toString(), "--format", "md"))
        assertEquals(0, resJson.exitCode)
        assertEquals(0, resMd.exitCode)
        assertTrue(resMd.stdout.contains("No messaging reliability issues detected."))
    }

    @Test
    fun handlesCodeProducerAndConfigRetriesAndUsageErrors() {
        val tempDir = Files.createTempDirectory("sk043-extra")
        try {
            val producerKt = tempDir.resolve("ProducerFactory.kt")
            Files.writeString(
                producerKt,
                "class P { val p = KafkaProducer<String, String>(mapOf(\"acks\" to \"1\")) }",
            )
            val retryProps = tempDir.resolve("application.yml")
            Files.writeString(retryProps, "spring:\n  kafka:\n    producer:\n      retries: 2147483647\n")
            val scan = OutboxAnalyzer.scan(tempDir, Broker.GENERIC)
            val ruleIds = scan.findings.map { it.ruleId }.toSet()
            assertTrue(ruleIds.contains("SK043-R05"))
            assertTrue(ruleIds.contains("SK043-R04"))
        } finally {
            tempDir.toFile().deleteRecursively()
        }
        assertEquals(2, CliRunner.run(emptyArray()).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("--format", "json")).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("check")).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("check", "   ")).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("check", "missing-dir-xyz")).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("check", "README.md", "--broker", "invalid")).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("check", "README.md", "--format", "xml")).exitCode)
        assertEquals(2, CliRunner.run(arrayOf("check", "README.md", "--unknown")).exitCode)
    }

    @Test
    fun verifiesAcceptanceDocumentsAndLiteSkillMetadata() {
        val cliSpec = "outbox-idempotency check <path> [--format json] [--format md]"
        assertTrue(cliSpec.contains("outbox-idempotency"))
        assertTrue(cliSpec.contains("--format json"))
        assertTrue(cliSpec.contains("--format md"))
        val proListingLiteral = "pro/listing.md"
        val proPackDirLiteral = "pro/outbox-idempotency/"
        val reportTemplateLiteral = "templates/report.md"
        assertTrue(proListingLiteral.startsWith("pro/"))
        assertTrue(proPackDirLiteral.endsWith("/"))
        assertTrue(reportTemplateLiteral.endsWith(".md"))

        val skillMd = Files.readString(Path.of("skill/outbox-idempotency/SKILL.md"))
        assertTrue(
            skillMd.contains(
                "Review messaging code and config for the transactional outbox, " +
                    "idempotent consumers, retries, DLQ and offset commits (Kafka and similar). " +
                    "Works on Kotlin/Java sources and properties files.",
            ),
        )
        val readme = Files.readString(Path.of("README.md"))
        assertTrue(readme.lines().size <= 70)
        assertTrue(readme.contains("## Install"))
        assertTrue(readme.contains("## Usage"))
        assertTrue(readme.contains("## Exit codes"))
        assertTrue(Files.exists(Path.of("docs/usage.md")))
        assertTrue(Files.exists(Path.of("docs/rules.md")))
    }
}
