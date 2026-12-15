package com.gyama.generated.smartcalendar.model

/** Safe, user-facing error (never contains message bodies or sender PII). */
sealed class AppError(val safeMessage: String) {
    data class PermissionDenied(val permission: String) : AppError("Permission denied: $permission")
    data class NoCalendarFound(val detail: String = "No writable calendar found") : AppError(detail)
    data class ValidationFailed(val detail: String) : AppError(detail)
    data class StorageFailed(val detail: String = "Could not save locally") : AppError(detail)
    data class Unknown(val detail: String = "Something went wrong") : AppError(detail)
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>

    fun isSuccess(): Boolean = this is Success
    fun getOrNull(): T? = (this as? Success)?.data
}
