package org.chumachou.taskmanager.exception

import org.springframework.http.HttpStatus

/**
 * Базовый класс для всех доменных исключений приложения.
 *
 * Использование sealed class гарантирует, что все подтипы определены в этом файле —
 * полный список ожидаемых ошибок виден с первого взгляда.
 * Каждый подтип несёт [httpStatus], который [GlobalExceptionHandler] использует
 * при формировании ответа — логика маппинга статусов не разбросана по коду.
 */
sealed class TaskManagerException(
    message: String,
    val httpStatus: HttpStatus,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

// ---- 404 Not Found ----

/** Выбрасывается, когда задача с запрошенным id не существует в БД. */
class TaskNotFoundException(id: Long) : TaskManagerException(
    message = "Task with id=$id not found",
    httpStatus = HttpStatus.NOT_FOUND,
)

// ---- 409 Conflict ----

/** Выбрасывается при попытке создать задачу с уже существующим заголовком (если включена уникальность). */
class TaskAlreadyExistsException(title: String) : TaskManagerException(
    message = "Task with title '$title' already exists",
    httpStatus = HttpStatus.CONFLICT,
)

// ---- 422 Unprocessable Entity ----

/**
 * Выбрасывается, когда запрошенный переход статуса не разрешён бизнес-правилами.
 * Например, перевод задачи из DONE обратно в NEW.
 */
class InvalidStatusTransitionException(
    from: String,
    to: String,
) : TaskManagerException(
    message = "Status transition from $from to $to is not allowed",
    httpStatus = HttpStatus.UNPROCESSABLE_ENTITY,
)

// ---- 503 Service Unavailable ----

/**
 * Оборачивает низкоуровневую ошибку подключения к БД.
 * Исходная причина сохраняется для внутреннего логирования, но никогда не передаётся клиенту.
 */
class DatabaseUnavailableException(cause: Throwable) : TaskManagerException(
    message = "Database is temporarily unavailable",
    httpStatus = HttpStatus.SERVICE_UNAVAILABLE,
    cause = cause,
)
