# Deterministic Static Analysis for Transactional Outbox and Idempotent Messaging

Status: accepted (generated, pending human review)

## Context

Teams building event-driven Kotlin and Java services with Kafka or RabbitMQ frequently suffer from dual writes, duplicate consumer execution, auto-commit data loss, unbounded retry loops, and unlocked outbox pollers.

## Decision

Implement a zero-dependency, deterministic static analyzer in Kotlin (plus POSIX awk/sh scripts for the Lite and Pro skill packs) that inspects Kotlin, Java, properties, and YAML files against rules SK043-R01 through SK043-R07 with strict size/depth bounds and byte-identical JSON/Markdown output.

## Consequences

The CLI and skill packs operate entirely offline without executing untrusted code or reading environment variables, while providing actionable findings and outbox SQL schemas.
