package sample

class PaymentListener {
    @KafkaListener(topics = ["payments"])
    fun onPayment(payload: String) {
        processPayment(payload)
    }
}
