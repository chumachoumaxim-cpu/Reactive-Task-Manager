package org.chumachou.taskmanager.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.chumachou.taskmanager.model.TaskStatus

@Schema(description = "Pagination and filter parameters for task list")
data class TaskPageRequest(
    @Schema(description = "Zero-based page number", example = "0", minimum = "0")
    @field:Min(value = 0, message = "Page must be >= 0")
    val page: Int = 0,

    @Schema(description = "Page size (1–100)", example = "20", minimum = "1", maximum = "100")
    @field:Min(value = 1, message = "Size must be >= 1")
    @field:Max(value = 100, message = "Size must be <= 100")
    val size: Int = 20,

    @Schema(description = "Optional status filter", example = "NEW", nullable = true)
    val status: TaskStatus? = null,
)
