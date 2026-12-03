package sample

class OrderService(
    private val repository: OrderRepository,
    private val kafkaTemplate: KafkaTemplate,
) {
    fun createOrder(order: Order) {
        repository.save(order)
        kafkaTemplate.send("orders", order.id, order.toJson())
    }
}
