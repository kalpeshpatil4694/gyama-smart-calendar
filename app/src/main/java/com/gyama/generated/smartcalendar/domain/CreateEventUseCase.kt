package com.gyama.generated.smartcalendar.domain

import com.gyama.generated.smartcalendar.data.CalendarRepository
import com.gyama.generated.smartcalendar.model.AppError
import com.gyama.generated.smartcalendar.model.AppResult
import com.gyama.generated.smartcalendar.model.DetectedEvent
import com.gyama.generated.smartcalendar.model.PendingStatus
import com.gyama.generated.smartcalendar.util.InputValidator

/**
 * Validates an approved event and writes it to the device calendar.
 * Returns a safe [AppResult]; never throws for permission/validation problems.
 */
class CreateEventUseCase(private val calendarRepository: CalendarRepository) {

    fun create(event: DetectedEvent): AppResult<DetectedEvent> {
        val validated = InputValidator.validateEvent(event)
        if (validated.isFailure) {
            return AppResult.Failure(
                AppError.ValidationFailed(validated.exceptionOrNull()?.message ?: "Invalid event")
            )
        }
        val clean = validated.getOrThrow()
        return when (val result = calendarRepository.insertEvent(clean)) {
            is AppResult.Success -> AppResult.Success(
                clean.copy(
                    status = PendingStatus.CREATED,
                    createdCalendarEventId = result.data
                )
            )
            is AppResult.Failure -> result
        }
    }
}
