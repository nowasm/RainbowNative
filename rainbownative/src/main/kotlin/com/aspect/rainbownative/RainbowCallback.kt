package com.aspect.rainbownative

/**
 * Generic callback interface for async operations.
 */
interface RainbowCallback<T> {
    fun onSuccess(result: T)
    fun onError(error: String)
}
