package org.chumachou.taskmanager.exception

import jakarta.validation.ConstraintViolationException
import org.chumachou.taskmanager.dto.response.ErrorResponse
import org.slf4j.LoggerFactory
import org.springframework.dao.DataAccessException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.FieldError
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.MethodNotAllowedException
import org.springframework.web.server.NotAcceptableStatusException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.ServerWebInputException
import org.springframework.web.server.UnsupportedMediaTypeStatusException
import java.util.UUID

/**
 * Централизованный обработчик исключений для всех контроллеров.
 *
 * Каждый хендлер следует одному контракту:
 *  - логирует исключение внутри с [traceId] для корреляции
 *  - возвращает структурированный [ErrorResponse], безопасный для клиента
 *    (без стектрейсов, имён внутренних классов и деталей БД)
 *
 * Приоритет хендлеров (от наиболее специфичного к наименее):
 *   доменные → валидация → HTTP-протокол → инфраструктура → catch-all
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)


    /**
     * Обрабатывает все подтипы [TaskManagerException].
     * HTTP-статус несёт само исключение, маппинг не нужен.
     */
    @ExceptionHandler(TaskManagerException::class)
    fun handleDomainException(
        ex: TaskManagerException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.debug("[{}] Доменное исключение {}: {}", traceId, ex.javaClass.simpleName, ex.message)
        return ResponseEntity
            .status(ex.httpStatus)
            .body(errorResponse(ex.httpStatus, ex.message ?: ex.javaClass.simpleName, exchange, traceId))
    }


    /**
     * Обрабатывает ошибки @Valid на @RequestBody — Spring собирает все ошибки полей
     * и выбрасывает это исключение после завершения привязки данных.
     */
    @ExceptionHandler(WebExchangeBindException::class)
    fun handleValidation(
        ex: WebExchangeBindException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        val details = ex.bindingResult.allErrors.associate { error ->
            val field = if (error is FieldError) error.field else "unknown"
            field to (error.defaultMessage ?: "Invalid value")
        }
        log.debug("[{}] Ошибка валидации: {}", traceId, details)
        return ResponseEntity
            .badRequest()
            .body(
                errorResponse(
                    status = HttpStatus.BAD_REQUEST,
                    message = "Validation failed",
                    exchange = exchange,
                    traceId = traceId,
                    details = details,
                )
            )
    }

    /**
     * Обрабатывает ошибки @Validated на @PathVariable и @RequestParam
     * (Bean Validation на уровне метода, не через привязку данных).
     */
    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(
        ex: ConstraintViolationException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        val details = ex.constraintViolations.associate { violation ->
            // propertyPath вида "deleteTask.id" — берём последний сегмент как имя поля
            violation.propertyPath.last().name to (violation.message ?: "Invalid value")
        }
        log.debug("[{}] Нарушение ограничения: {}", traceId, details)
        return ResponseEntity
            .badRequest()
            .body(
                errorResponse(
                    status = HttpStatus.BAD_REQUEST,
                    message = "Validation failed",
                    exchange = exchange,
                    traceId = traceId,
                    details = details,
                )
            )
    }

    /**
     * Обрабатывает некорректный JSON, неизвестные значения enum и несоответствие типов в теле запроса.
     * Реальная ошибка десериализации логируется внутри, но никогда не отправляется клиенту,
     * чтобы не раскрывать имена классов и внутреннюю структуру.
     */
    @ExceptionHandler(ServerWebInputException::class)
    fun handleBadInput(
        ex: ServerWebInputException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.debug("[{}] Некорректный ввод [{}]: {}", traceId, ex.javaClass.simpleName, ex.message)
        return ResponseEntity
            .badRequest()
            .body(
                errorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid request format or unrecognized value",
                    exchange,
                    traceId
                )
            )
    }

    /** Обрабатывает обращения к существующим путям с HTTP-методом, который не поддерживается (например PUT /api/tasks). */
    @ExceptionHandler(MethodNotAllowedException::class)
    fun handleMethodNotAllowed(
        ex: MethodNotAllowedException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.debug("[{}] Метод не разрешён: {}", traceId, ex.message)
        return ResponseEntity
            .status(HttpStatus.METHOD_NOT_ALLOWED)
            .body(errorResponse(HttpStatus.METHOD_NOT_ALLOWED, "HTTP method not allowed", exchange, traceId))
    }

    /** Обрабатывает запросы с Content-Type, который сервер не может принять (например text/plain вместо application/json). */
    @ExceptionHandler(UnsupportedMediaTypeStatusException::class)
    fun handleUnsupportedMediaType(
        ex: UnsupportedMediaTypeStatusException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.debug("[{}] Неподдерживаемый тип контента: {}", traceId, ex.message)
        return ResponseEntity
            .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
            .body(errorResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type", exchange, traceId))
    }

    /** Обрабатывает запросы, где заголовок Accept не может быть удовлетворён ни одним доступным форматом ответа. */
    @ExceptionHandler(NotAcceptableStatusException::class)
    fun handleNotAcceptable(
        ex: NotAcceptableStatusException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.debug("[{}] Неприемлемый формат: {}", traceId, ex.message)
        return ResponseEntity
            .status(HttpStatus.NOT_ACCEPTABLE)
            .body(errorResponse(HttpStatus.NOT_ACCEPTABLE, "Requested media type not producible", exchange, traceId))
    }

    /** Перехватывает собственные [ResponseStatusException] Spring (например, выброшенные внутренностями фреймворка). */
    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatus(
        ex: ResponseStatusException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        val status = HttpStatus.valueOf(ex.statusCode.value())
        log.debug("[{}] ResponseStatusException {}: {}", traceId, status, ex.message)
        return ResponseEntity
            .status(status)
            .body(errorResponse(status, "Request could not be processed", exchange, traceId))
    }


    /**
     * Обрабатывает все ошибки Spring JDBC / DataSource (отказ соединения, таймаут запроса и т.д.).
     *
     * Полное исключение логируется с уровнем ERROR для алертинга, но клиент
     * получает только общий 503 — детали БД не должны утекать наружу.
     */
    @ExceptionHandler(DataAccessException::class)
    fun handleDataAccess(
        ex: DataAccessException,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.error("[{}] Ошибка базы данных: {}", traceId, ex.message, ex)
        return ResponseEntity
            .status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(errorResponse(HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable", exchange, traceId))
    }


    /**
     * Последний рубеж — перехватывает всё, что не поймано выше.
     * Логируется с ERROR для срабатывания алертов; клиенту возвращается общий 500.
     */
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(
        ex: Exception,
        exchange: ServerWebExchange,
    ): ResponseEntity<ErrorResponse> {
        val traceId = traceId(exchange)
        log.error("[{}] Неожиданная ошибка [{}]: {}", traceId, ex.javaClass.simpleName, ex.message, ex)
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", exchange, traceId))
    }


    /**
     * Возвращает traceId из входящего заголовка [X-Trace-Id],
     * или генерирует новый UUID, если заголовок отсутствует.
     * Тот же ID записывается в заголовок ответа в [RequestLoggingFilter].
     */
    private fun traceId(exchange: ServerWebExchange): String =
        exchange.request.headers.getFirst("X-Trace-Id")
            ?: UUID.randomUUID().toString()

    /** Формирует единообразный [ErrorResponse] из переданных параметров. */
    private fun errorResponse(
        status: HttpStatus,
        message: String,
        exchange: ServerWebExchange,
        traceId: String,
        details: Map<String, String>? = null,
    ) = ErrorResponse(
        status = status.value(),
        error = status.reasonPhrase,
        message = message,
        path = exchange.request.path.value(),
        traceId = traceId,
        details = details,
    )
}
