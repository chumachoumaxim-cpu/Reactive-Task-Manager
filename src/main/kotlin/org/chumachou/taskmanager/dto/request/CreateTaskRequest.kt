package org.chumachou.taskmanager.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

@Schema(description = "Request body for creating a new task")
data class CreateTaskRequest(
    @Schema(description = "Task title", example = "Prepare monthly report", minLength = 3, maxLength = 100)
    @field:NotBlank(message = "Title must not be blank")
    @field:Size(min = 3, max = 100, message = "Title must be between 3 and 100 characters")
    @field:Pattern(
        regexp = "^[^\\p{Cntrl}]*$",
        message = "Title must not contain control characters",
    )
    val title: String,

    @Schema(
        description = "Optional task description",
        example = "Include Q1 financial data",
        maxLength = 2000,
        nullable = true
    )
    @field:Size(max = 2000, message = "Description must not exceed 2000 characters")
    @field:Pattern(
        regexp = "^[^\\p{Cntrl}]*$",
        message = "Description must not contain control characters",
    )
    val description: String? = null,
)
