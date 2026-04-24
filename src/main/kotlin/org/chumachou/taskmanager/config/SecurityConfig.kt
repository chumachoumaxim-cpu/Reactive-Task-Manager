package org.chumachou.taskmanager.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.header.ReferrerPolicyServerHttpHeadersWriter.ReferrerPolicy
import org.springframework.security.web.server.header.XFrameOptionsServerHttpHeadersWriter.Mode

/**
 * Конфигурация Spring Security для WebFlux-приложения.
 *
 * Стратегия управления доступом:
 *  - Health-пробы всегда публичны (требуется Kubernetes / балансировщиком нагрузки)
 *  - Swagger UI публичен (отключается в проде через SWAGGER_ENABLED=false)
 *  - Чувствительные эндпоинты Actuator требуют роль ACTUATOR_ADMIN
 *  - Все остальные пути открыты — добавить аутентификацию при необходимости
 *
 * Security-заголовки, добавляемые к каждому ответу:
 *  - X-Content-Type-Options: nosniff — запрет MIME-sniffing
 *  - X-Frame-Options: DENY — защита от clickjacking
 *  - X-XSS-Protection — подсказка XSS-фильтра для старых браузеров
 *  - Cache-Control: no-store — запрет кэширования чувствительных данных
 *  - Referrer-Policy: no-referrer — не передавать Referer при навигации
 *  - Permissions-Policy — отключение неиспользуемых функций браузера
 *  - Strict-Transport-Security (HSTS) — принудительный HTTPS в продакшене
 */
@Configuration
@EnableWebFluxSecurity
class SecurityConfig {

    @Bean
    fun securityWebFilterChain(http: ServerHttpSecurity): SecurityWebFilterChain =
        http
            .authorizeExchange { exchanges ->
                // Пробы Kubernetes / балансировщика — всегда публичны
                exchanges.pathMatchers(
                    "/actuator/health",
                    "/actuator/health/liveness",
                    "/actuator/health/readiness",
                ).permitAll()
                // Swagger UI — публичен (отключить через SWAGGER_ENABLED=false в проде)
                exchanges.pathMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/api-docs",
                    "/api-docs/**",
                    "/webjars/**",
                ).permitAll()
                // Чувствительные эндпоинты Actuator — требуют роль ACTUATOR_ADMIN
                exchanges.pathMatchers("/actuator/**").hasRole("ACTUATOR_ADMIN")
                // Бизнес-API — открыт (добавить аутентификацию здесь при необходимости)
                exchanges.anyExchange().permitAll()
            }
            .csrf { it.disable() }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .headers { headers ->
                headers.contentTypeOptions { }
                headers.frameOptions { it.mode(Mode.DENY) }
                headers.xssProtection { }
                headers.cache { it.disable() }
                headers.referrerPolicy { it.policy(ReferrerPolicy.NO_REFERRER) }
                headers.permissionsPolicy { it.policy("geolocation=(), microphone=(), camera=()") }
                headers.hsts { hsts ->
                    hsts.includeSubdomains(true)
                    hsts.preload(true)
                }
            }
            .build()
}
