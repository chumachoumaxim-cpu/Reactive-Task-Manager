package org.chumachou.taskmanager.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull
import org.chumachou.taskmanager.model.TaskStatus

@Schema(description = "Request body for updating task status")
data class UpdateStatusRequest(
    @Schema(description = "New task status", example = "IN_PROGRESS")
    @field:NotNull(message = "Status must not be null")
    val status: TaskStatus,
)
