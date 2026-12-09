package com.example.core.base

/**
 * Marker interface for immutable MVVM UI state snapshots.
 */
interface UiState

/**
 * Marker interface for one-shot MVVM UI events (e.g., snackbars, export feedback, navigation).
 */
interface UiEvent

/**
 * Type-safe state wrapper for asynchronous operations.
 */
sealed interface ResourceState<out T> {
    data object Idle : ResourceState<Nothing>
    data object Loading : ResourceState<Nothing>
    data class Success<T>(val data: T) : ResourceState<T>
    data class Error(val message: String, val cause: Throwable? = null) : ResourceState<Nothing>
}
