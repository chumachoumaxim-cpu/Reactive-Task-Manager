package org.chumachou.taskmanager.config

import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.core.annotation.Order
import org.springframework.http.server.reactive.ServerHttpResponse
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebFilter
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono
import java.util.UUID

/**
 * Логирует каждый HTTP-запрос: метод, путь, статус, время выполнения и traceId.
 * Заполняет MDC, чтобы все последующие записи в логах несли тот же traceId.
 *
 * Ключи MDC:
 *   traceId — из заголовка X-Trace-Id или сгенерированный UUID
 *   method — HTTP-метод (GET, POST, …)
 *   path — путь запроса
 *   status — HTTP-статус ответа (устанавливается после отправки ответа)
 *   durationMs — полное время выполнения запроса в миллисекундах
 */
@Component
@Order(1)
class RequestLoggingFilter : WebFilter {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun filter(exchange: ServerWebExchange, chain: WebFilterChain): Mono<Void> {
        val traceId = exchange.request.headers.getFirst(TRACE_ID_HEADER)
            ?: UUID.randomUUID().toString()

        val method = exchange.request.method.name()
        val path = exchange.request.path.value()
        val start = System.currentTimeMillis()

        exchange.response.headers.set(TRACE_ID_HEADER, traceId)

        return chain.filter(exchange)
            .doOnSubscribe {
                MDC.put(MDC_TRACE_ID, traceId)
                MDC.put(MDC_METHOD, method)
                MDC.put(MDC_PATH, path)
                log.debug("[{}] --> {} {}", traceId, method, path)
            }
            .doFinally {
                val status = statusCode(exchange.response)
                val durationMs = System.currentTimeMillis() - start

                MDC.put(MDC_STATUS, status.toString())
                MDC.put(MDC_DURATION_MS, durationMs.toString())

                logRequest(traceId, method, path, status, durationMs)

                MDC.remove(MDC_TRACE_ID)
                MDC.remove(MDC_METHOD)
                MDC.remove(MDC_PATH)
                MDC.remove(MDC_STATUS)
                MDC.remove(MDC_DURATION_MS)
            }
    }

    private fun logRequest(traceId: String, method: String, path: String, status: Int, durationMs: Long) {
        val msg = "[{}] <-- {} {} {} ({}ms)"
        when {
            status >= 500 -> log.error(msg, traceId, method, path, status, durationMs)
            status >= 400 -> log.warn(msg, traceId, method, path, status, durationMs)
            else -> log.info(msg, traceId, method, path, status, durationMs)
        }
    }

    private fun statusCode(response: ServerHttpResponse): Int =
        response.statusCode?.value() ?: 0

    companion object {
        const val TRACE_ID_HEADER = "X-Trace-Id"
        private const val MDC_TRACE_ID = "traceId"
        private const val MDC_METHOD = "method"
        private const val MDC_PATH = "path"
        private const val MDC_STATUS = "status"
        private const val MDC_DURATION_MS = "durationMs"
    }
}
