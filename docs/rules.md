# Rules Reference

## SK043-R01 — Dual Write Without Transactional Outbox

- **What**: Detects functions that perform both a database write (`repository.save`, `entityManager.persist`, `jdbcTemplate.update`) and a broker publish (`kafkaTemplate.send`, `producer.send`, `rabbitTemplate.convertAndSend`) without referencing an outbox table or repository.
- **Why**: If the database transaction commits and the broker publish fails (or vice versa), state diverges between the database and downstream consumers.
- **Fix**: Persist domain state and an `outbox_event` record in the same local database transaction, and publish events asynchronously from a dedicated outbox relay.
- **Heuristic caveat**: Pattern matching inspects function-scoped blocks; custom wrapper methods around broker sends may require manual verification.

## SK043-R02 — Consumer Without Deduplication or Inbox Check

- **What**: Detects `@KafkaListener`, `@RabbitListener`, or `@JmsListener` methods that do not check a deduplication key or processed-message inbox.
- **Why**: At-least-once delivery guarantees that duplicate messages will arrive during consumer rebalances or broker retries.
- **Fix**: Record processed `message_id` / `event_id` values in an inbox table with a unique constraint or enforce idempotent upserts before applying side effects.
- **Heuristic caveat**: Deduplication implemented in a downstream service or database stored procedure is not visible in the listener body.

## SK043-R03 — Auto-Commit Enabled on Consumer

- **What**: Detects `enable.auto.commit=true` or `enable-auto-commit: true` in consumer configuration files.
- **Why**: Periodic background offset commits can mark messages as consumed before processing finishes, causing message loss on crash.
- **Fix**: Set `enable.auto.commit=false` and commit offsets only after idempotent processing succeeds.
- **Heuristic caveat**: Applies to `.properties`, `.yml`, and `.yaml` files.

## SK043-R04 — Unbounded Retries, Missing Backoff, or Missing DLQ

- **What**: Detects retry definitions (`DefaultErrorHandler`, `@Retryable`, `retries=...`) with unbounded attempts (`Long.MAX_VALUE`), no backoff policy, or no Dead Letter Queue (`DeadLetterPublishingRecoverer` / DLQ topic).
- **Why**: Poison-pill messages block partition progress indefinitely or overwhelm downstream systems with tight retry loops.
- **Fix**: Configure a bounded retry count, exponential backoff, and a Dead Letter Queue recoverer.
- **Heuristic caveat**: Checks co-occurrence of retry, backoff, and DLQ tokens in the configuration block.

## SK043-R05 — Producer Without `acks=all` and `enable.idempotence=true`

- **What**: Detects producer code or configuration lacking `acks=all` (or `-1`) and `enable.idempotence=true`.
- **Why**: Without idempotent producer settings and full ISR acknowledgments, transient network retries can duplicate or lose records.
- **Fix**: Set both `acks=all` and `enable.idempotence=true` on every producer configuration.
- **Heuristic caveat**: Modern Kafka clients enable idempotence by default only when conflicting settings (`acks=1`) are not present; explicit configuration prevents accidental downgrade.

## SK043-R06 — Swallowed Exception in Consumer Listener

- **What**: Detects `catch` blocks inside message listeners that neither rethrow the exception nor forward the failed record to a DLQ.
- **Why**: Swallowing an exception causes the consumer container to commit the offset as if processing succeeded, silently dropping the failed event.
- **Fix**: Rethrow the exception so the error handler manages retries/DLQ, or explicitly publish to the DLQ before acknowledging.
- **Heuristic caveat**: Inspects `catch` bodies inside listener functions.

## SK043-R07 — Outbox Poller Without `FOR UPDATE SKIP LOCKED`

- **What**: Detects `SELECT ... FROM outbox` polling queries that omit `FOR UPDATE SKIP LOCKED`.
- **Why**: Multiple concurrent poller instances reading the same unlocked rows will publish duplicate events.
- **Fix**: Append `FOR UPDATE SKIP LOCKED` to the outbox batch selection query.
- **Heuristic caveat**: Applies to SQL polling queries embedded in source files; CDC-based relays (Debezium) do not use SQL polling.
