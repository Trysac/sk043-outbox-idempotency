# Project record

## Objective

Review messaging code and configuration for the transactional outbox, idempotent consumers, retries, DLQ and offset commits (Kafka and similar). Works on Kotlin/Java sources and properties files.

## Scope

- Static analysis of Kotlin (`.kt`) and Java (`.java`) source files.
- Static analysis of configuration files (`.properties`, `.yml`, `.yaml`).
- Enforcement of messaging reliability rules SK043-R01 through SK043-R07.
- Deterministic reporting in JSON and Markdown formats.
- Enforcement of safety limits on filesystem traversal and input processing.

## Out of scope

- Connecting to live message brokers or clusters.
- Operational performance tuning or cluster dimensioning.
- Guaranteeing exactly-once delivery semantics at the network or protocol level.

## Effort metrics

| Metric | Value |
|---|---|
| Tokens (input / output) | 1793177 / 35117 |
| Hours (human) | pending measurement |
| Cost (USD) | 0.9473 |

## Factory run sk043 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | google/gemini-4-argon | yes | 7916 | 20567 | 0 | 0 | 0.4430 |
| 2026-12-03 | fix-1 | google/gemini-3.8-flash | no | 88469 | 757 | 0 | 191861 | 0.0836 |
| 2026-12-03 | fix-2 | google/gemini-3.8-flash | no | 165548 | 11215 | 0 | 582846 | 0.2099 |
| 2026-12-03 | fix-3 | google/gemini-3.8-flash | no | 84677 | 567 | 0 | 203682 | 0.0809 |
| 2026-12-03 | audit | google/gemini-3.8-flash | no | 128511 | 775 | 0 | 321075 | 0.1234 |
| 2026-12-03 | docs | google/gemini-3.1-flash-lite | no | 18592 | 1236 | 0 | 0 | 0.0065 |

Total: $0.9473. Prices: vertex line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
