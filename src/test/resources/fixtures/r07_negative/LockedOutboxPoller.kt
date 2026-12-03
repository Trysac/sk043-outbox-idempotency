package sample

class LockedOutboxPoller {
    val query =
        "SELECT id, payload FROM outbox_event WHERE published_at IS NULL " +
            "ORDER BY created_at LIMIT 50 FOR UPDATE SKIP LOCKED"
}
