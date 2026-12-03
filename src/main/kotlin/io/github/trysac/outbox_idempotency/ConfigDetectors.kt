package io.github.trysac.outbox_idempotency

/** Internal detectors for configuration files (`.properties`, `.yml`, `.yaml`). */
internal object ConfigDetectors {
    private val autoCommitRegex =
        Regex("(enable\\.auto\\.commit|enable-auto-commit)\\s*[:=]\\s*true")
    private val producerSectionRegex =
        Regex("(producer|bootstrap\\.servers|bootstrap-servers|acks|idempotence)")
    private val acksAllRegex = Regex("\\backs\\s*[:=]\\s*(all|-1)\"?")
    private val idempotenceRegex =
        Regex("(enable\\.idempotence|enable-idempotence)\\s*[:=]\\s*true")
    private val retryLineRegex = Regex("\\bretries\\s*[:=]\\s*\\d+")
    private val zeroRetryRegex = Regex("\\bretries\\s*[:=]\\s*0\\b")
    private val backoffRegex = Regex("backoff", RegexOption.IGNORE_CASE)
    private val dlqRegex = Regex("(dlq|dlt|dead-letter|dead_letter)", RegexOption.IGNORE_CASE)

    fun checkAutoCommitConfig(
        file: String,
        lines: List<String>,
        findings: MutableList<Finding>,
    ) {
        lines.forEachIndexed { idx, line ->
            if (!line.trimStart().startsWith("#") && autoCommitRegex.containsMatchIn(line)) {
                findings.add(
                    Finding(
                        ruleId = "SK043-R03",
                        severity = "error",
                        file = file,
                        line = idx + 1,
                        message = "Consumer configuration enables auto-commit (enable.auto.commit=true).",
                    ),
                )
            }
        }
    }

    fun checkProducerConfig(
        file: String,
        lines: List<String>,
        content: String,
        findings: MutableList<Finding>,
    ) {
        val hasProducerSection = producerSectionRegex.containsMatchIn(content)
        val isConsumerOnly =
            content.contains("enable.auto.commit") && !content.contains("producer") && !content.contains("acks")
        if (!hasProducerSection || isConsumerOnly) {
            return
        }
        val hasAcksAll = acksAllRegex.containsMatchIn(content)
        val hasIdempotence = idempotenceRegex.containsMatchIn(content)
        if (!hasAcksAll || !hasIdempotence) {
            val line = findFirstMatchingLine(lines, "producer", "acks", "idempotence", "bootstrap")
            findings.add(
                Finding(
                    ruleId = "SK043-R05",
                    severity = "error",
                    file = file,
                    line = line,
                    message = "Producer configuration is missing acks=all or enable.idempotence=true.",
                ),
            )
        }
    }

    fun checkConfigRetries(
        file: String,
        lines: List<String>,
        content: String,
        findings: MutableList<Finding>,
    ) {
        val retryLineIdx =
            lines.indexOfFirst {
                !it.trimStart().startsWith("#") && retryLineRegex.containsMatchIn(it)
            }
        if (retryLineIdx < 0) {
            return
        }
        val retryLine = lines[retryLineIdx]
        val unbounded = retryLine.contains("2147483647") || zeroRetryRegex.containsMatchIn(retryLine)
        val hasBackoff = backoffRegex.containsMatchIn(content)
        val hasDlq = dlqRegex.containsMatchIn(content)
        if (unbounded || !hasBackoff || !hasDlq) {
            findings.add(
                Finding(
                    ruleId = "SK043-R04",
                    severity = "error",
                    file = file,
                    line = retryLineIdx + 1,
                    message = "Retry configuration lacks bounded attempts, backoff policy, or Dead Letter Queue.",
                ),
            )
        }
    }

    private fun findFirstMatchingLine(
        lines: List<String>,
        vararg tokens: String,
    ): Int {
        val index = lines.indexOfFirst { line -> tokens.any { token -> line.contains(token) } }
        return if (index >= 0) index + 1 else 1
    }
}
