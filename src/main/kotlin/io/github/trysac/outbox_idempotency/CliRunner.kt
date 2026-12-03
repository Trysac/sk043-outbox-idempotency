package io.github.trysac.outbox_idempotency

import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * Result of executing the `outbox-idempotency` command-line interface.
 *
 * @property exitCode Process exit code (`0` clean, `1` findings found, `2` usage error).
 * @property stdout Rendered report written to standard output.
 * @property stderr Diagnostic message written to standard error when [exitCode] is `2`.
 */
public data class CliResult(
    public val exitCode: Int,
    public val stdout: String,
    public val stderr: String = "",
)

/** Command-line parser and runner for `outbox-idempotency`. */
public object CliRunner {
    /** Exit code when no findings are reported. */
    public const val EXIT_OK: Int = 0

    /** Exit code when one or more error findings are reported. */
    public const val EXIT_FINDINGS: Int = 1

    /** Exit code when CLI arguments or target paths are invalid. */
    public const val EXIT_USAGE: Int = 2

    private const val USAGE_TEXT: String =
        "Usage: outbox-idempotency check <path> [--broker kafka|rabbit|generic] [--format json|md]"

    /**
     * Executes the CLI with [args] without terminating the JVM.
     */
    public fun run(args: Array<String>): CliResult =
        try {
            val parsed = parseArgs(args)
            val report = OutboxAnalyzer.scan(Path.of(parsed.targetPath), parsed.broker)
            val rendered = ReportFormatter.format(report, parsed.format)
            val code = if (report.findings.isEmpty()) EXIT_OK else EXIT_FINDINGS
            CliResult(exitCode = code, stdout = rendered)
        } catch (ex: OutboxIdempotencyException) {
            CliResult(
                exitCode = EXIT_USAGE,
                stdout = "",
                stderr = "Error [${ex.code}]: ${ex.message}\n$USAGE_TEXT\n",
            )
        }

    /** JVM entry point for the `outbox-idempotency` CLI. */
    @JvmStatic
    public fun main(args: Array<String>) {
        val result = run(args)
        if (result.stdout.isNotEmpty()) {
            print(result.stdout)
        }
        if (result.stderr.isNotEmpty()) {
            System.err.print(result.stderr)
        }
        exitProcess(result.exitCode)
    }

    private data class ParsedCliArgs(
        val targetPath: String,
        val broker: Broker,
        val format: OutputFormat,
    )

    private fun extractTargetPath(args: Array<String>): Pair<Int, String> {
        val check = checkCommandAndPath(args)
        if (check != null) {
            throw check
        }
        val startIdx = if (args[0] == "check") 1 else 0
        val path = args[startIdx].trim()
        return Pair(startIdx + 1, path)
    }

    private fun checkCommandAndPath(args: Array<String>): OutboxIdempotencyException? =
        when {
            args.isEmpty() -> {
                OutboxIdempotencyException("MISSING_ARGS", "No command arguments provided")
            }

            args[0].startsWith("-") -> {
                OutboxIdempotencyException("MISSING_COMMAND", "Expected 'check <path>'")
            }

            args[0] == "check" && args.size < 2 -> {
                OutboxIdempotencyException("MISSING_PATH", "Missing target <path> argument")
            }

            (if (args[0] == "check") args[1] else args[0]).trim().isEmpty() -> {
                BlankInputException()
            }

            else -> {
                null
            }
        }

    private fun parseArgs(args: Array<String>): ParsedCliArgs {
        val (nextIdx, targetPath) = extractTargetPath(args)
        var idx = nextIdx
        var broker = Broker.KAFKA
        var format = OutputFormat.JSON
        while (idx < args.size) {
            val (newBroker, newFormat, newIdx) = parseOption(args, idx, broker, format)
            broker = newBroker
            format = newFormat
            idx = newIdx
        }
        return ParsedCliArgs(targetPath = targetPath, broker = broker, format = format)
    }

    private fun parseOption(
        args: Array<String>,
        idx: Int,
        currentBroker: Broker,
        currentFormat: OutputFormat,
    ): Triple<Broker, OutputFormat, Int> =
        when (val flag = args[idx]) {
            "--broker" -> {
                val value = requireFlagValue(args, idx, "MISSING_BROKER_VALUE", "--broker")
                Triple(Broker.fromCli(value), currentFormat, idx + 2)
            }

            "--format" -> {
                val value = requireFlagValue(args, idx, "MISSING_FORMAT_VALUE", "--format")
                Triple(currentBroker, OutputFormat.fromCli(value), idx + 2)
            }

            else -> {
                throw OutboxIdempotencyException("UNKNOWN_ARGUMENT", "Unknown argument: $flag")
            }
        }

    private fun requireFlagValue(
        args: Array<String>,
        idx: Int,
        code: String,
        flag: String,
    ): String =
        args.getOrNull(idx + 1)
            ?: throw OutboxIdempotencyException(code, "Missing value for $flag")
}
