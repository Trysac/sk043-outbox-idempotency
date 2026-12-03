package io.github.trysac.outbox_idempotency

/** Renders a [ScanReport] into deterministic JSON or Markdown text. */
public object ReportFormatter {
    /** Formats [report] according to [format]. */
    public fun format(
        report: ScanReport,
        format: OutputFormat,
    ): String =
        when (format) {
            OutputFormat.JSON -> formatJson(report)
            OutputFormat.MD -> formatMarkdown(report)
        }

    private fun formatJson(report: ScanReport): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"broker\": \"${escapeJson(report.broker.cliName)}\",\n")
        sb.append("  \"findingCount\": ${report.findings.size},\n")
        sb.append("  \"findings\": [")
        if (report.findings.isEmpty()) {
            sb.append("],\n")
        } else {
            sb.append("\n")
            report.findings.forEachIndexed { index, finding ->
                sb.append("    {\n")
                sb.append("      \"ruleId\": \"${escapeJson(finding.ruleId)}\",\n")
                sb.append("      \"severity\": \"${escapeJson(finding.severity)}\",\n")
                sb.append("      \"file\": \"${escapeJson(finding.file)}\",\n")
                sb.append("      \"line\": ${finding.line},\n")
                sb.append("      \"message\": \"${escapeJson(finding.message)}\"\n")
                val comma = if (index + 1 < report.findings.size) "," else ""
                sb.append("    }$comma\n")
            }
            sb.append("  ],\n")
        }
        sb.append("  \"suggestedOutboxSql\": \"${escapeJson(report.suggestedOutboxSql)}\"\n")
        sb.append("}\n")
        return sb.toString()
    }

    private fun formatMarkdown(report: ScanReport): String {
        val sb = StringBuilder()
        sb.append("# Outbox & Idempotency Audit Report\n\n")
        sb.append("- **Broker profile**: `${report.broker.cliName}`\n")
        sb.append("- **Findings**: ${report.findings.size}\n\n")
        if (report.findings.isEmpty()) {
            sb.append("No messaging reliability issues detected.\n")
        } else {
            sb.append("## Findings\n\n")
            sb.append("| Rule | Severity | Location | Message |\n")
            sb.append("| --- | --- | --- | --- |\n")
            for (finding in report.findings) {
                sb.append(
                    "| `${finding.ruleId}` | ${finding.severity} | " +
                        "`${finding.file}:${finding.line}` | ${finding.message} |\n",
                )
            }
            sb.append("\n## Suggested Outbox Schema\n\n")
            sb.append("```sql\n${report.suggestedOutboxSql}\n```\n")
        }
        return sb.toString()
    }

    private fun escapeJson(value: String): String =
        buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
}
