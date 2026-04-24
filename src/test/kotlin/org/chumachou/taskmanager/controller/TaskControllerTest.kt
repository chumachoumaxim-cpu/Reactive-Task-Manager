package org.chumachou.taskmanager.controller

import org.chumachou.taskmanager.dto.request.TaskPageRequest
import org.chumachou.taskmanager.dto.response.PageResponse
import org.chumachou.taskmanager.exception.GlobalExceptionHandler
import org.chumachou.taskmanager.exception.InvalidStatusTransitionException
import org.chumachou.taskmanager.exception.TaskNotFoundException
import org.chumachou.taskmanager.fixtures.TaskFixtures
import org.chumachou.taskmanager.model.TaskStatus
import org.chumachou.taskmanager.service.TaskService
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataAccessResourceFailureException
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.csrf
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono

@WebFluxTest(controllers = [TaskController::class])
@Import(GlobalExceptionHandler::class)
class TaskControllerTest {

    @Autowired
    lateinit var webTestClient: WebTestClient

    @MockitoBean
    lateinit var taskService: TaskService

    private val response = TaskFixtures.taskResponse()

    // ---- POST /api/tasks ----

    @Test
    @WithMockUser
    fun `POST api-tasks returns 201 with created task`() {
        whenever(taskService.createTask(any())).thenReturn(Mono.just(response))

        webTestClient.mutateWith(csrf()).post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":"Prepare report","description":"Monthly financial report"}""")
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.status").isEqualTo("NEW")
            .jsonPath("$.title").isEqualTo("Prepare report")
    }

    @Test
    @WithMockUser
    fun `POST api-tasks returns 400 when title is blank`() {
        webTestClient.mutateWith(csrf()).post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":""}""")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.status").isEqualTo(400)
            .jsonPath("$.details.title").exists()
            .jsonPath("$.path").isEqualTo("/api/tasks")
            .jsonPath("$.traceId").exists()
            .jsonPath("$.timestamp").exists()
    }

    @Test
    @WithMockUser
    fun `POST api-tasks returns 400 when title is too short`() {
        webTestClient.mutateWith(csrf()).post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"title":"ab"}""")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.details.title").exists()
    }

    @Test
    @WithMockUser
    fun `POST api-tasks returns 400 when title contains control characters`() {
        webTestClient.mutateWith(csrf()).post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"title\":\"valid\\u0000title\"}")
            .exchange()
            .expectStatus().isBadRequest
    }

    // ---- GET /api/tasks ----

    @Test
    @WithMockUser
    fun `GET api-tasks returns 200 with page response`() {
        val page = PageResponse(listOf(response), 0, 10, 1L, 1)
        whenever(taskService.getTasks(any<TaskPageRequest>())).thenReturn(Mono.just(page))

        webTestClient.get().uri("/api/tasks?page=0&size=10")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.totalElements").isEqualTo(1)
            .jsonPath("$.totalPages").isEqualTo(1)
            .jsonPath("$.content[0].id").isEqualTo(1)
    }

    @Test
    @WithMockUser
    fun `GET api-tasks returns 400 when size exceeds maximum`() {
        webTestClient.get().uri("/api/tasks?page=0&size=101")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.status").isEqualTo(400)
            .jsonPath("$.details.size").exists()
    }

    @Test
    @WithMockUser
    fun `GET api-tasks returns 400 when page is negative`() {
        webTestClient.get().uri("/api/tasks?page=-1&size=10")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.details.page").exists()
    }

    @Test
    @WithMockUser
    fun `GET api-tasks with status filter passes status to service`() {
        val page = PageResponse(listOf(response), 0, 10, 1L, 1)
        whenever(taskService.getTasks(any<TaskPageRequest>())).thenReturn(Mono.just(page))

        webTestClient.get().uri("/api/tasks?page=0&size=10&status=NEW")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content[0].status").isEqualTo("NEW")
    }

    // ---- GET /api/tasks/{id} ----

    @Test
    @WithMockUser
    fun `GET api-tasks-id returns 200 when task exists`() {
        whenever(taskService.getTaskById(1L)).thenReturn(Mono.just(response))

        webTestClient.get().uri("/api/tasks/1")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.title").isEqualTo("Prepare report")
    }

    @Test
    @WithMockUser
    fun `GET api-tasks-id returns 400 when id is negative`() {
        webTestClient.get().uri("/api/tasks/-1")
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.status").isEqualTo(400)
            .jsonPath("$.path").isEqualTo("/api/tasks/-1")
    }

    @Test
    @WithMockUser
    fun `GET api-tasks-id returns 404 with structured error when task not found`() {
        whenever(taskService.getTaskById(99L)).thenReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.get().uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.status").isEqualTo(404)
            .jsonPath("$.error").isEqualTo("Not Found")
            .jsonPath("$.message").isEqualTo("Task with id=99 not found")
            .jsonPath("$.path").isEqualTo("/api/tasks/99")
            .jsonPath("$.traceId").exists()
            .jsonPath("$.timestamp").exists()
    }

    @Test
    @WithMockUser
    fun `GET api-tasks-id returns 503 when database is unavailable`() {
        whenever(taskService.getTaskById(1L))
            .thenReturn(Mono.error(DataAccessResourceFailureException("Connection refused")))

        webTestClient.get().uri("/api/tasks/1")
            .exchange()
            .expectStatus().isEqualTo(503)
            .expectBody()
            .jsonPath("$.status").isEqualTo(503)
            .jsonPath("$.message").isEqualTo("Service temporarily unavailable")
            // DB details must never leak to client
            .jsonPath("$.message").value<String> { msg ->
                assert(!msg.contains("Connection")) { "DB details leaked in response" }
            }
    }

    // ---- PATCH /api/tasks/{id}/status ----

    @Test
    @WithMockUser
    fun `PATCH api-tasks-id-status returns 200 with updated task`() {
        val updated = response.copy(status = TaskStatus.DONE)
        whenever(taskService.updateStatus(eq(1L), any())).thenReturn(Mono.just(updated))

        webTestClient.mutateWith(csrf()).patch().uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status":"DONE"}""")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DONE")
    }

    @Test
    @WithMockUser
    fun `PATCH api-tasks-id-status returns 404 when task not found`() {
        whenever(taskService.updateStatus(eq(99L), any())).thenReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.mutateWith(csrf()).patch().uri("/api/tasks/99/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status":"DONE"}""")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.status").isEqualTo(404)
    }

    @Test
    @WithMockUser
    fun `PATCH api-tasks-id-status returns 422 on invalid status transition`() {
        whenever(taskService.updateStatus(eq(1L), any()))
            .thenReturn(Mono.error(InvalidStatusTransitionException("DONE", "NEW")))

        webTestClient.mutateWith(csrf()).patch().uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status":"NEW"}""")
            .exchange()
            .expectStatus().isEqualTo(422)
            .expectBody()
            .jsonPath("$.status").isEqualTo(422)
            .jsonPath("$.message").exists()
    }

    @Test
    @WithMockUser
    fun `PATCH api-tasks-id-status returns 400 on invalid status value`() {
        webTestClient.mutateWith(csrf()).patch().uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""{"status":"INVALID_STATUS"}""")
            .exchange()
            .expectStatus().isBadRequest
    }

    // ---- DELETE /api/tasks/{id} ----

    @Test
    @WithMockUser
    fun `DELETE api-tasks-id returns 204`() {
        whenever(taskService.deleteTask(1L)).thenReturn(Mono.empty())

        webTestClient.mutateWith(csrf()).delete().uri("/api/tasks/1")
            .exchange()
            .expectStatus().isNoContent
    }

    @Test
    @WithMockUser
    fun `DELETE api-tasks-id returns 404 when task not found`() {
        whenever(taskService.deleteTask(99L)).thenReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.mutateWith(csrf()).delete().uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
    }

    @Test
    @WithMockUser
    fun `DELETE api-tasks-id returns 400 when id is negative`() {
        webTestClient.mutateWith(csrf()).delete().uri("/api/tasks/-5")
            .exchange()
            .expectStatus().isBadRequest
    }

    // ---- Trace ID propagation ----

    @Test
    @WithMockUser
    fun `error response contains provided X-Trace-Id header`() {
        whenever(taskService.getTaskById(99L)).thenReturn(Mono.error(TaskNotFoundException(99L)))

        webTestClient.get().uri("/api/tasks/99")
            .header("X-Trace-Id", "test-trace-123")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.traceId").isEqualTo("test-trace-123")
    }
}
