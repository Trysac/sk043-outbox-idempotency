package sample

class BoundedRetryConfig {
    fun errorHandler(recoverer: DeadLetterPublishingRecoverer): DefaultErrorHandler =
        DefaultErrorHandler(recoverer, ExponentialBackOff())
}
