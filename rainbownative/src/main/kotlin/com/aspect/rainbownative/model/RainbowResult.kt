package com.aspect.rainbownative.model

/**
 * Sealed class representing operation results.
 */
sealed class RainbowResult<out T> {
    data class Success<T>(val data: T) : RainbowResult<T>()
    data class Error(val message: String, val code: Int = -1) : RainbowResult<Nothing>()

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error

    fun getOrNull(): T? = (this as? Success)?.data
    fun errorOrNull(): String? = (this as? Error)?.message

    inline fun <R> fold(
        onSuccess: (T) -> R,
        onError: (String) -> R
    ): R = when (this) {
        is Success -> onSuccess(data)
        is Error -> onError(message)
    }
}
