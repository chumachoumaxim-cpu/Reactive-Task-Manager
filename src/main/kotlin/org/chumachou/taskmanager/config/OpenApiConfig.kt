package org.chumachou.taskmanager.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.info.License
import io.swagger.v3.oas.models.servers.Server
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/**
 * Настраивает спецификацию OpenAPI 3, доступную по адресу `/api-docs`,
 * и отображаемую Swagger UI по адресу `/swagger-ui.html`.
 */
@Configuration
class OpenApiConfig {

    @Bean
    fun openApi(
        @Value("\${server.port:8080}") serverPort: String,
        @Value("\${info.application.version:\${project.version:unknown}}") version: String,
    ): OpenAPI = OpenAPI()
        .info(
            Info()
                .title("Reactive Task Manager API")
                .version(version)
                .description(
                    """
                    REST API для управления задачами.
                    
                    Поддерживает создание, получение, обновление статуса и удаление задач.
                    Все списочные эндпоинты поддерживают пагинацию и опциональную фильтрацию по статусу.
                    """.trimIndent()
                )
                .contact(
                    Contact()
                        .name("Task Manager Team")
                        .email("dev@chumachou.org")
                )
                .license(
                    License()
                        .name("MIT")
                )
        )
        .servers(
            listOf(
                Server().url("http://localhost:$serverPort").description("Локальная среда"),
            )
        )
}
