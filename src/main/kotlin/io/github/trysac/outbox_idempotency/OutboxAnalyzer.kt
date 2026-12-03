package io.github.trysac.outbox_idempotency

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name

/**
 * Deterministic filesystem scanner for messaging outbox, idempotency, DLQ, and offset rules.
 */
public object OutboxAnalyzer {
    /** Maximum size in bytes of any single source or configuration file inspected. */
    public const val MAX_FILE_SIZE_BYTES: Long = 1_048_576L

    /** Maximum directory traversal depth when scanning a project tree. */
    public const val MAX_DIRECTORY_DEPTH: Int = 32

    /** Maximum number of files inspected in a single scan invocation. */
    public const val MAX_FILES_SCANNED: Int = 5_000

    private val codeExtensions = setOf("kt", "java")
    private val configExtensions = setOf("properties", "yml", "yaml")

    /**
     * Scans [target] (a regular file or directory) under the given [broker] profile.
     *
     * @throws OutboxIdempotencyException if [target] does not exist or exceeds safety limits
     */
    public fun scan(
        target: Path,
        broker: Broker = Broker.KAFKA,
    ): ScanReport {
        if (!Files.exists(target)) {
            throw OutboxIdempotencyException(
                code = "PATH_NOT_FOUND",
                message = "Target path does not exist: ${target.fileName ?: target}",
            )
        }
        val root = if (target.isDirectory()) target else (target.parent ?: target)
        val files = collectTargetFiles(target)
        val findings = mutableListOf<Finding>()
        for (file in files) {
            val size = Files.size(file)
            if (size > MAX_FILE_SIZE_BYTES) {
                throw OutboxIdempotencyException(
                    code = "FILE_TOO_LARGE",
                    message = "File exceeds maximum size limit of $MAX_FILE_SIZE_BYTES bytes: ${file.name}",
                )
            }
            val relPath =
                root
                    .relativize(file)
                    .toString()
                    .replace('\\', '/')
                    .ifEmpty { file.name }
            val text = Files.readString(file, StandardCharsets.UTF_8)
            val ext = file.extension.lowercase()
            if (ext in codeExtensions) {
                findings.addAll(RuleDetectors.analyzeCodeFile(relPath, text))
            } else if (ext in configExtensions) {
                findings.addAll(RuleDetectors.analyzeConfigFile(relPath, text))
            }
        }
        return ScanReport(
            broker = broker,
            findings = findings.sorted(),
        )
    }

    private fun collectTargetFiles(target: Path): List<Path> {
        if (target.isRegularFile()) {
            return if (isSupportedFile(target)) listOf(target) else emptyList()
        }
        val collected = mutableListOf<Path>()
        Files.walk(target, MAX_DIRECTORY_DEPTH).use { stream ->
            stream
                .filter { it.isRegularFile() && isSupportedFile(it) }
                .forEach { current ->
                    collected.add(current)
                    if (collected.size > MAX_FILES_SCANNED) {
                        throw OutboxIdempotencyException(
                            code = "TOO_MANY_FILES",
                            message = "Directory exceeds max scanned files limit ($MAX_FILES_SCANNED)",
                        )
                    }
                }
        }
        return collected.sortedBy { it.toString().replace('\\', '/') }
    }

    private fun isSupportedFile(path: Path): Boolean {
        val ext = path.extension.lowercase()
        return ext in codeExtensions || ext in configExtensions
    }
}
