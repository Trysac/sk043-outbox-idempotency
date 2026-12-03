package sample

class IdempotentPaymentListener(
    private val inbox: ProcessedMessageRepository,
) {
    @KafkaListener(topics = ["payments"])
    fun onPayment(
        messageId: String,
        payload: String,
    ) {
        if (inbox.existsByMessageId(messageId)) return
        processPayment(payload)
    }
}
