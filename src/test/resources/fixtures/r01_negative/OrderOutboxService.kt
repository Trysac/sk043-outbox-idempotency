package sample

class OrderOutboxService(
    private val repository: OrderRepository,
    private val outboxRepository: OutboxRepository,
) {
    fun createOrder(order: Order) {
        repository.save(order)
        outboxRepository.save(OutboxEvent(order.id, "OrderCreated", order.toJson()))
    }
}
