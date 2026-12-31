package com.yigitozgumus.perseus.internal

import com.yigitozgumus.perseus.NavigationHandle
import com.yigitozgumus.perseus.PerseusResult
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/**
 * Reliable one-shot result bus for cross-screen result passing.
 *
 * Results are keyed by correlation ID for scoped delivery. A correlation can
 * complete exactly once with either success or cancellation. Each handle keeps its
 * own stream, so observing after a child completes is safe even once the bus has
 * dropped the stream because its entry or scope was removed.
 */
internal class ResultBusAdapter {

    private val streams = ConcurrentHashMap<String, ResultStream>()

    /**
     * Complete the given correlation ID with a success value. Duplicate completions are
     * ignored, as are results for a correlation that no handle is tracking.
     */
    fun <R : Any> send(correlationId: String, result: R) {
        streams[correlationId]?.complete(ResultCompletion.Success(result))
    }

    /**
     * Complete the given correlation ID as cancelled, unless it already completed, and stop
     * tracking it. Call when the owning entry or scope is removed.
     */
    fun cancel(correlationId: String) {
        streams.remove(correlationId)?.complete(ResultCompletion.Cancelled)
    }

    /** Create a [NavigationHandle] that observes results for the given correlation ID. */
    fun createHandle(correlationId: String): NavigationHandle =
        HandleImpl(correlationId, streamFor(correlationId), this)

    private suspend fun <T : Any> awaitResult(
        correlationId: String,
        stream: ResultStream,
        type: KClass<T>,
    ): PerseusResult<T> = try {
        stream.completion.filterNotNull().first().toPublicResult(type, correlationId)
    } finally {
        if (stream.isComplete) streams.remove(correlationId, stream)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <R : Any> observeSuccess(
        correlationId: String,
        stream: ResultStream,
    ): Flow<R> = flow {
        when (val result = awaitResult(correlationId, stream, Any::class)) {
            is PerseusResult.Success -> emit(result.value as R)
            PerseusResult.Cancelled -> Unit
        }
    }

    fun streamCount(): Int = streams.size

    private fun streamFor(correlationId: String): ResultStream =
        streams.getOrPut(correlationId) { ResultStream() }

    private class HandleImpl(
        override val correlationId: String,
        private val stream: ResultStream,
        private val resultBus: ResultBusAdapter,
    ) : NavigationHandle {
        override suspend fun <T : Any> awaitResult(type: KClass<T>): PerseusResult<T> =
            resultBus.awaitResult(correlationId, stream, type)

        override fun <T : Any> resultFlow(type: KClass<T>): Flow<PerseusResult<T>> = flow {
            emit(awaitResult(type))
        }

        @Deprecated(
            message = "Use awaitResult(type) or resultFlow(type) for typed success/cancellation handling.",
            replaceWith = ReplaceWith("resultFlow(R::class)"),
        )
        @Suppress("DEPRECATION")
        override fun <R : Any> observeResult(): Flow<R> =
            resultBus.observeSuccess(correlationId, stream)
    }

    private class ResultStream {
        private val completed = AtomicReference<ResultCompletion?>(null)
        val completion = MutableStateFlow<ResultCompletion?>(null)
        val isComplete: Boolean get() = completed.get() != null

        fun complete(result: ResultCompletion) {
            if (completed.compareAndSet(null, result)) {
                completion.value = result
            }
        }
    }

    private sealed interface ResultCompletion {
        data class Success(val value: Any) : ResultCompletion
        data object Cancelled : ResultCompletion
    }

    private fun <T : Any> ResultCompletion.toPublicResult(
        type: KClass<T>,
        correlationId: String,
    ): PerseusResult<T> = when (this) {
        ResultCompletion.Cancelled -> PerseusResult.Cancelled
        is ResultCompletion.Success -> {
            check(type.isInstance(value)) {
                "Perseus result type mismatch for correlationId=$correlationId. " +
                    "Expected ${type.qualifiedName ?: type.simpleName}, received " +
                    (value::class.qualifiedName ?: value::class.simpleName ?: value::class.java.name) + "."
            }
            @Suppress("UNCHECKED_CAST")
            PerseusResult.Success(value as T)
        }
    }
}
