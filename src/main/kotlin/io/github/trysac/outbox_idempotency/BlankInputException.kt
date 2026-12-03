package io.github.trysac.outbox_idempotency

/**
 * Base exception for outbox-idempotency validation and usage errors.
 *
 * @property code Stable machine-readable error code.
 */
public open class OutboxIdempotencyException(
    public val code: String,
    message: String,
) : IllegalArgumentException(sanitizeMessage(message)) {
    /** Companion helper for message sanitization. */
    public companion object {
        private const val MAX_MESSAGE_LENGTH: Int = 200

        /** Truncates [raw] so error messages never exceed 200 characters. */
        public fun sanitizeMessage(raw: String): String =
            if (raw.length <= MAX_MESSAGE_LENGTH) {
                raw
            } else {
                raw.substring(0, MAX_MESSAGE_LENGTH)
            }
    }
}

/** Thrown when a required text input is empty or contains only whitespace. */
public class BlankInputException :
    OutboxIdempotencyException(
        code = "BLANK_INPUT",
        message = "input is blank",
    )
