package org.chumachou.taskmanager.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Positive
import org.chumachou.taskmanager.dto.request.CreateTaskRequest
import org.chumachou.taskmanager.dto.request.TaskPageRequest
import org.chumachou.taskmanager.dto.request.UpdateStatusRequest
import org.chumachou.taskmanager.dto.response.ErrorResponse
import org.chumachou.taskmanager.dto.response.PageResponse
import org.chumachou.taskmanager.dto.response.TaskResponse
import org.chumachou.taskmanager.service.TaskService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@Tag(name = "Tasks", description = "Task management operations")
@Validated
@RestController
@RequestMapping("/api/tasks", produces = [MediaType.APPLICATION_JSON_VALUE])
class TaskController(private val taskService: TaskService) {

    @Operation(summary = "Create a new task")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "Task created successfully"),
        ApiResponse(
            responseCode = "400", description = "Validation failed",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))],
        ),
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createTask(@Valid @RequestBody request: CreateTaskRequest): Mono<TaskResponse> =
        taskService.createTask(request)

    @Operation(
        summary = "Get paginated list of tasks",
        description = "Supports optional filtering by status. Sorted by createdAt DESC."
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Tasks retrieved successfully"),
        ApiResponse(
            responseCode = "400", description = "Invalid pagination parameters",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))],
        ),
    )
    @GetMapping
    fun getTasks(@Valid pageRequest: TaskPageRequest): Mono<PageResponse<TaskResponse>> =
        taskService.getTasks(pageRequest)

    @Operation(summary = "Get task by ID")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Task found"),
        ApiResponse(
            responseCode = "404", description = "Task not found",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))],
        ),
    )
    @GetMapping("/{id}")
    fun getTaskById(
        @Parameter(description = "Task ID", example = "1")
        @PathVariable @Positive(message = "Id must be a positive number") id: Long,
    ): Mono<TaskResponse> =
        taskService.getTaskById(id)

    @Operation(summary = "Update task status")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "Status updated successfully"),
        ApiResponse(
            responseCode = "404", description = "Task not found",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))],
        ),
        ApiResponse(
            responseCode = "422", description = "Invalid status transition",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))],
        ),
    )
    @PatchMapping("/{id}/status")
    fun updateStatus(
        @Parameter(description = "Task ID", example = "1")
        @PathVariable @Positive(message = "Id must be a positive number") id: Long,
        @Valid @RequestBody request: UpdateStatusRequest,
    ): Mono<TaskResponse> =
        taskService.updateStatus(id, request)

    @Operation(summary = "Delete task by ID")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "Task deleted successfully"),
        ApiResponse(
            responseCode = "404", description = "Task not found",
            content = [Content(schema = Schema(implementation = ErrorResponse::class))],
        ),
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteTask(
        @Parameter(description = "Task ID", example = "1")
        @PathVariable @Positive(message = "Id must be a positive number") id: Long,
    ): Mono<Void> =
        taskService.deleteTask(id)
}
