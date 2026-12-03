package sample

class SwallowingListener {
    @KafkaListener(topics = ["invoices"])
    fun handle(
        messageId: String,
        payload: String,
    ) {
        if (existsByMessageId(messageId)) return
        try {
            parseInvoice(payload)
        } catch (ex: RuntimeException) {
            logger.warn("ignored")
        }
    }
}
