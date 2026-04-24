package org.chumachou.taskmanager.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "Unified error response returned for all error cases")
data class ErrorResponse(
    @Schema(description = "HTTP status code", example = "404")
    val status: Int,

    @Schema(description = "HTTP status reason phrase", example = "Not Found")
    val error: String,

    @Schema(description = "Human-readable error description", example = "Task with id=99 not found")
    val message: String,

    @Schema(description = "Request path that produced the error", example = "/api/tasks/99")
    val path: String,

    @Schema(description = "Correlation ID for log tracing", example = "550e8400-e29b-41d4-a716-446655440000")
    val traceId: String,

    @Schema(description = "Error timestamp (UTC)")
    val timestamp: Instant = Instant.now(),

    @Schema(description = "Field-level validation errors, present only for 400 responses", nullable = true)
    val details: Map<String, String>? = null,
)
