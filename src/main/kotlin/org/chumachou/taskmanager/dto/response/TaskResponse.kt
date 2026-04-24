package org.chumachou.taskmanager.dto.response

import io.swagger.v3.oas.annotations.media.Schema
import org.chumachou.taskmanager.model.Task
import org.chumachou.taskmanager.model.TaskStatus
import java.time.OffsetDateTime

@Schema(description = "Task representation returned by the API")
data class TaskResponse(
    @Schema(description = "Unique task identifier", example = "1")
    val id: Long,

    @Schema(description = "Task title", example = "Prepare monthly report")
    val title: String,

    @Schema(description = "Task description", example = "Include Q1 financial data", nullable = true)
    val description: String?,

    @Schema(description = "Current task status", example = "NEW")
    val status: TaskStatus,

    @Schema(description = "Creation timestamp (UTC)", example = "2026-03-26T12:00:00Z")
    val createdAt: OffsetDateTime,

    @Schema(description = "Last update timestamp (UTC)", example = "2026-03-26T12:00:00Z")
    val updatedAt: OffsetDateTime,
) {
    companion object {
        fun from(task: Task) = TaskResponse(
            id = task.id,
            title = task.title,
            description = task.description,
            status = task.status,
            createdAt = task.createdAt,
            updatedAt = task.updatedAt,
        )
    }
}
