package sample

class DlqForwardingListener {
    @KafkaListener(topics = ["invoices"])
    fun handle(
        messageId: String,
        payload: String,
    ) {
        if (existsByMessageId(messageId)) return
        try {
            parseInvoice(payload)
        } catch (ex: RuntimeException) {
            publishToDlq(payload, ex)
            throw ex
        }
    }
}
