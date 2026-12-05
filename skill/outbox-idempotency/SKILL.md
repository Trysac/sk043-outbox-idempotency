---
name: outbox-idempotency
description: "Review messaging code and config for the transactional outbox, idempotent consumers, retries, DLQ and offset commits (Kafka and similar). Works on Kotlin/Java sources and properties files."
metadata:
  version: "1.0.0"
---

# Outbox & Idempotency Messaging Reviewer (Lite)

## When to Use

Activate this skill when the user asks to:
- Review a Kafka or RabbitMQ producer or consumer for duplicate messages or lost events.
- Inspect `@KafkaListener`, `KafkaProducer`, or `enable.auto.commit` settings.
- Check methods that write to a database and call `send` in the same function.

## When NOT to use

- Payment and webhook handlers: use webhook-payment-idempotency-review.
- Timeouts and retries on synchronous calls: use resilience-review.
- Consumer code outside Kotlin and Java: the scan reads Kotlin/Java sources and properties files only.
- Broker sizing, partitions and cluster operations: this review covers application code and client config, not the broker.
- Schema changes for the outbox table: use zero-downtime-migrations.

## Agent Flow

1. Identify producer classes, consumer listeners, and configuration files (`.kt`, `.java`, `.properties`, `.yml`).
2. Run the POSIX Lite scanner script on the target path:
   ```sh
   sh skill/outbox-idempotency/scripts/scan.sh <path>
   ```
3. For every database write paired with a broker `send` (`SK043-R01`), verify whether a transactional outbox table is used.
4. Check consumer auto-commit settings (`SK043-R03`) and producer idempotence settings (`SK043-R05`).
5. Consult `skill/outbox-idempotency/references/checklist.md` and propose minimal code/config fixes plus the outbox table schema.

## Exit Codes

- `0`: No findings.
- `1`: One or more findings (`file:line: RULE message`).
- `2`: Usage error.
