package sample

class RetryConfig {
    fun errorHandler(): DefaultErrorHandler = DefaultErrorHandler(FixedBackOff(1000L, Long.MAX_VALUE))
}
