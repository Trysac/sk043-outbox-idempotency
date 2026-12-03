package io.github.trysac.outbox_idempotency

/** Text helpers and core models for outbox-idempotency. */
public object Text {
    /** Maximum allowed input length for [normalize]. */
    public const val MAX_INPUT_LENGTH: Int = 65_536

    /**
     * Trims surrounding whitespace and lower-cases [input].
     *
     * @throws BlankInputException when nothing is left after trimming
     * @throws OutboxIdempotencyException when [input] exceeds [MAX_INPUT_LENGTH]
     */
    public fun normalize(input: String): String {
        if (input.length > MAX_INPUT_LENGTH) {
            throw OutboxIdempotencyException("INPUT_TOO_LARGE", "input exceeds max length")
        }
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            throw BlankInputException()
        }
        return trimmed.lowercase()
    }
}
