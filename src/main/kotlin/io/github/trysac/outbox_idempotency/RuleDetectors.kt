package io.github.trysac.outbox_idempotency

/** Rule evaluation helpers for Kotlin, Java, and configuration sources. */
public object RuleDetectors {
    private val dbWriteRegex =
        Regex(
            "\\b(repository\\.(save|saveAndFlush|delete|insert|update)|" +
                "entityManager\\.(persist|merge)|jdbcTemplate\\.(update|execute)|" +
                "dslContext\\.insertInto|session\\.save)\\b",
        )
    private val brokerSendRegex =
        Regex(
            "\\b(kafkaTemplate\\.send|producer\\.send|rabbitTemplate\\.(convertAndSend|send)|" +
                "jmsTemplate\\.send|eventPublisher\\.publish)\\b",
        )
    private val outboxMentionRegex =
        Regex(
            "\\b(outbox|Outbox|outboxRepository|outbox_event|outbox_messages)\\b",
        )
    private val listenerAnnotationRegex =
        Regex(
            "@(KafkaListener|RabbitListener|JmsListener)\\b",
        )
    private val dedupEvidenceRegex =
        Regex(
            "\\b(idempotency|idempotent|dedup|deduplication|processedMessage|" +
                "processed_message|inbox|existsByMessageId|existsByEventId|" +
                "existsById|insertIgnore|onConflictDoNothing)\\b",
            RegexOption.IGNORE_CASE,
        )
    private val retrySignalRegex =
        Regex(
            "(@Retryable|@RetryableTopic|RetryTemplate|DefaultErrorHandler|" +
                "SeekToCurrentErrorHandler|SimpleRetryPolicy|retry\\s*\\()",
        )
    private val retryBoundAndDlqRegex =
        Regex(
            "(DeadLetterPublishingRecoverer|deadLetter|dlq|dlt|@RetryableTopic|" +
                "FixedBackOff|ExponentialBackOff|BackOff|maxAttempts|attempts)",
            RegexOption.IGNORE_CASE,
        )
    private val catchBlockRegex = Regex("\\bcatch\\s*\\([^)]*\\)\\s*\\{([^}]*)\\}")
    private val rethrowOrDlqRegex =
        Regex(
            "\\b(throw\\b|dlq|deadLetter|recoverer|publishToDlq|sendToDlq|nack|reject)",
            RegexOption.IGNORE_CASE,
        )
    private val outboxSelectRegex =
        Regex(
            "SELECT\\b[\\s\\S]{0,160}\\bFROM\\s+(outbox|outbox_event|outbox_messages)\\b",
            RegexOption.IGNORE_CASE,
        )
    private val skipLockedRegex = Regex("FOR\\s+UPDATE\\s+SKIP\\s+LOCKED", RegexOption.IGNORE_CASE)

    private const val REQUIRED_RETRY_SIGNALS = 2
    private const val OUTBOX_SNIPPET_WINDOW = 120

    private data class CodeBlock(
        val startLine: Int,
        val text: String,
    )

    private fun splitFunctionBlocks(content: String): List<CodeBlock> {
        val lines = content.lines()
        val declRegex =
            Regex(
                "(^\\s*@(KafkaListener|RabbitListener|JmsListener|Transactional|Retryable|RetryableTopic)|" +
                    "\\bfun\\s+\\w+|\\b(public|private|protected)\\s+[\\w<>\\[\\]]+\\s+\\w+\\s*\\()",
            )
        val starts = mutableListOf<Int>()
        var idx = 0
        while (idx < lines.size) {
            if (declRegex.containsMatchIn(lines[idx])) {
                starts.add(idx)
                while (idx + 1 < lines.size && lines[idx].trimStart().startsWith("@")) {
                    idx++
                }
            }
            idx++
        }
        if (starts.isEmpty()) {
            return listOf(CodeBlock(1, content))
        }
        return starts.mapIndexed { pos, startIdx ->
            val endIdx = if (pos + 1 < starts.size) starts[pos + 1] else lines.size
            CodeBlock(startIdx + 1, lines.subList(startIdx, endIdx).joinToString("\n"))
        }
    }

    /** Evaluates code rules (`SK043-R01`, `R02`, `R04`, `R05`, `R06`, `R07`) on source files. */
    public fun analyzeCodeFile(
        relativePath: String,
        content: String,
    ): List<Finding> {
        val findings = mutableListOf<Finding>()
        val blocks = splitFunctionBlocks(content)
        for (block in blocks) {
            checkBlockRules(relativePath, block, findings)
        }
        checkCodeProducerConfig(relativePath, content, findings)
        checkOutboxPoller(relativePath, content, findings)
        return findings
    }

    private fun checkBlockRules(
        file: String,
        block: CodeBlock,
        findings: MutableList<Finding>,
    ) {
        checkDualWrite(file, block, findings)
        checkListenerRules(file, block, findings)
        checkRetryRules(file, block, findings)
    }

    /** Evaluates configuration rules (`SK043-R03`, `SK043-R04`, `SK043-R05`) on config files. */
    public fun analyzeConfigFile(
        relativePath: String,
        content: String,
    ): List<Finding> {
        val findings = mutableListOf<Finding>()
        val lines = content.lines()
        ConfigDetectors.checkAutoCommitConfig(relativePath, lines, findings)
        ConfigDetectors.checkProducerConfig(relativePath, lines, content, findings)
        ConfigDetectors.checkConfigRetries(relativePath, lines, content, findings)
        return findings
    }

    private fun checkDualWrite(
        file: String,
        block: CodeBlock,
        findings: MutableList<Finding>,
    ) {
        val hasDbWrite = dbWriteRegex.containsMatchIn(block.text)
        val hasSend = brokerSendRegex.containsMatchIn(block.text)
        val hasOutbox = outboxMentionRegex.containsMatchIn(block.text)
        if (hasDbWrite && hasSend && !hasOutbox) {
            findings.add(
                Finding(
                    ruleId = "SK043-R01",
                    severity = "error",
                    file = file,
                    line = block.startLine,
                    message = "Database write and broker send in the same function without transactional outbox.",
                ),
            )
        }
    }

    private fun checkListenerRules(
        file: String,
        block: CodeBlock,
        findings: MutableList<Finding>,
    ) {
        if (!listenerAnnotationRegex.containsMatchIn(block.text)) {
            return
        }
        if (!dedupEvidenceRegex.containsMatchIn(block.text)) {
            findings.add(
                Finding(
                    ruleId = "SK043-R02",
                    severity = "error",
                    file = file,
                    line = block.startLine,
                    message = "Consumer listener lacks deduplication key or idempotent inbox check.",
                ),
            )
        }
        for (match in catchBlockRegex.findAll(block.text)) {
            val catchBody = match.groupValues[1]
            if (!rethrowOrDlqRegex.containsMatchIn(catchBody)) {
                val offsetLines = block.text.substring(0, match.range.first).count { it == '\n' }
                findings.add(
                    Finding(
                        ruleId = "SK043-R06",
                        severity = "error",
                        file = file,
                        line = block.startLine + offsetLines,
                        message = "Consumer catch block swallows exception without rethrowing or forwarding to DLQ.",
                    ),
                )
            }
        }
    }

    private fun checkRetryRules(
        file: String,
        block: CodeBlock,
        findings: MutableList<Finding>,
    ) {
        if (!retrySignalRegex.containsMatchIn(block.text)) {
            return
        }
        val unbounded =
            block.text.contains("Long.MAX_VALUE") ||
                block.text.contains("Int.MAX_VALUE") ||
                block.text.contains("Integer.MAX_VALUE") ||
                block.text.contains("UNBOUNDED")
        val hasDlqAndBackoff = retryBoundAndDlqRegex.findAll(block.text).count() >= REQUIRED_RETRY_SIGNALS
        if (unbounded || !hasDlqAndBackoff) {
            findings.add(
                Finding(
                    ruleId = "SK043-R04",
                    severity = "error",
                    file = file,
                    line = block.startLine,
                    message = "Retry configuration lacks bounded attempts, backoff policy, or Dead Letter Queue.",
                ),
            )
        }
    }

    private fun checkCodeProducerConfig(
        file: String,
        content: String,
        findings: MutableList<Finding>,
    ) {
        val mentionsProducer =
            content.contains("KafkaProducer") ||
                content.contains("ProducerConfig.") ||
                content.contains("DefaultKafkaProducerFactory")
        if (!mentionsProducer) {
            return
        }
        val hasAcksAll = Regex("(ACKS_CONFIG|acks)[^\\n]*(all|-1)").containsMatchIn(content)
        val hasIdempotence =
            Regex("(ENABLE_IDEMPOTENCE_CONFIG|enable\\.idempotence)[^\\n]*true")
                .containsMatchIn(content)
        if (!hasAcksAll || !hasIdempotence) {
            val line = findFirstMatchingLine(content.lines(), "KafkaProducer", "ProducerConfig", "ProducerFactory")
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

    private fun checkOutboxPoller(
        file: String,
        content: String,
        findings: MutableList<Finding>,
    ) {
        for (match in outboxSelectRegex.findAll(content)) {
            val windowEnd = (match.range.last + OUTBOX_SNIPPET_WINDOW).coerceAtMost(content.length)
            val snippet = content.substring(match.range.first, windowEnd)
            if (!skipLockedRegex.containsMatchIn(snippet)) {
                val line = 1 + content.substring(0, match.range.first).count { it == '\n' }
                findings.add(
                    Finding(
                        ruleId = "SK043-R07",
                        severity = "error",
                        file = file,
                        line = line,
                        message = "Outbox poller SELECT query lacks FOR UPDATE SKIP LOCKED row locking.",
                    ),
                )
            }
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
