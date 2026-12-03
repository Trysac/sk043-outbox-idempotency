# Outbox & Idempotency Lite Checklist

## 1. Transactional Outbox (`SK043-R01`)
- [ ] Database state changes and `outbox_event` insertions occur within the same `@Transactional` boundary.
- [ ] Broker `send` calls are never invoked directly inside the domain transaction method.

## 2. Consumer Offset Management (`SK043-R03`)
- [ ] `enable.auto.commit=false` is configured explicitly.
- [ ] Offsets are committed only after idempotent processing completes.

## 3. Idempotent Producer (`SK043-R05`)
- [ ] `acks=all` (or `acks=-1`) is set.
- [ ] `enable.idempotence=true` is enabled.

## Recommended Outbox Schema

```sql
CREATE TABLE outbox_event (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(128) NOT NULL,
    aggregate_id VARCHAR(128) NOT NULL,
    event_type VARCHAR(128) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NULL
);
```
