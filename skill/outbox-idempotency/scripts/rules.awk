FNR == 1 {
    if (file_name != "") {
        flush_file()
    }
    file_name = FILENAME
    has_db = 0
    has_send = 0
    has_outbox = 0
    send_line = 1
    has_prod = 0
    has_acks = 0
    has_idem = 0
    prod_line = 1
}

{
    if ($0 ~ /repository\.(save|delete|insert|update)|entityManager\.(persist|merge)|jdbcTemplate\.(update|execute)/) {
        has_db = 1
    }
    if ($0 ~ /(kafkaTemplate|producer|rabbitTemplate|jmsTemplate)\.(send|convertAndSend)/) {
        has_send = 1
        if (send_line == 1) send_line = FNR
    }
    if ($0 ~ /outbox|Outbox|outbox_event/) {
        has_outbox = 1
    }
    if ($0 !~ /^[[:space:]]*#/ && $0 ~ /(enable\.auto\.commit|enable-auto-commit)[[:space:]]*[:=][[:space:]]*true/) {
        printf "%s:%d: SK043-R03 enable.auto.commit=true risks message loss or duplicate processing\n", file_name, FNR
    }
    if ($0 ~ /KafkaProducer|ProducerConfig|bootstrap\.servers|acks[[:space:]]*[:=]|enable\.idempotence/) {
        has_prod = 1
        if (prod_line == 1) prod_line = FNR
    }
    if ($0 ~ /(ACKS_CONFIG|acks)[^\n]*(all|-1)/) {
        has_acks = 1
    }
    if ($0 ~ /(ENABLE_IDEMPOTENCE_CONFIG|enable\.idempotence|enable-idempotence)[^\n]*true/) {
        has_idem = 1
    }
}

function flush_file() {
    if (has_db && has_send && !has_outbox) {
        printf "%s:%d: SK043-R01 database write and send in same unit without outbox\n", file_name, send_line
    }
    if (has_prod && (!has_acks || !has_idem)) {
        printf "%s:%d: SK043-R05 producer missing acks=all or enable.idempotence=true\n", file_name, prod_line
    }
}

END {
    if (file_name != "") {
        flush_file()
    }
}
