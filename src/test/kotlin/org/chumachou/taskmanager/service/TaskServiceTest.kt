package org.chumachou.taskmanager.service

import org.chumachou.taskmanager.dto.request.CreateTaskRequest
import org.chumachou.taskmanager.dto.request.TaskPageRequest
import org.chumachou.taskmanager.dto.request.UpdateStatusRequest
import org.chumachou.taskmanager.exception.TaskNotFoundException
import org.chumachou.taskmanager.fixtures.TaskFixtures
import org.chumachou.taskmanager.model.TaskStatus
import org.chumachou.taskmanager.repository.TaskRepository
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import reactor.core.scheduler.Schedulers
import reactor.test.StepVerifier

class TaskServiceTest {

    private val repository: TaskRepository = mock()
    private val service = TaskServiceImpl(repository, Schedulers.immediate())

    private val task = TaskFixtures.task()

    @Test
    fun `createTask returns TaskResponse on success`() {
        whenever(repository.save(task.title, task.description)).thenReturn(task)

        StepVerifier.create(service.createTask(CreateTaskRequest(task.title, task.description)))
            .expectNextMatches { it.id == task.id && it.status == TaskStatus.NEW }
            .verifyComplete()
    }

    @Test
    fun `getTaskById returns TaskResponse when task exists`() {
        whenever(repository.findById(task.id)).thenReturn(task)

        StepVerifier.create(service.getTaskById(task.id))
            .expectNextMatches { it.id == task.id && it.title == task.title }
            .verifyComplete()
    }

    @Test
    fun `getTaskById emits TaskNotFoundException when task not found`() {
        whenever(repository.findById(99L)).thenReturn(null)

        StepVerifier.create(service.getTaskById(99L))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `updateStatus returns updated TaskResponse`() {
        val updated = task.copy(status = TaskStatus.DONE, updatedAt = task.updatedAt.plusMinutes(1))
        whenever(repository.updateStatus(task.id, TaskStatus.DONE)).thenReturn(updated)

        StepVerifier.create(service.updateStatus(task.id, UpdateStatusRequest(TaskStatus.DONE)))
            .expectNextMatches { it.status == TaskStatus.DONE }
            .verifyComplete()
    }

    @Test
    fun `updateStatus emits TaskNotFoundException when task not found`() {
        whenever(repository.updateStatus(99L, TaskStatus.DONE)).thenReturn(null)

        StepVerifier.create(service.updateStatus(99L, UpdateStatusRequest(TaskStatus.DONE)))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `deleteTask completes when task exists`() {
        whenever(repository.deleteById(task.id)).thenReturn(true)

        StepVerifier.create(service.deleteTask(task.id))
            .verifyComplete()

        verify(repository).deleteById(task.id)
    }

    @Test
    fun `deleteTask emits TaskNotFoundException when task not found`() {
        whenever(repository.deleteById(99L)).thenReturn(false)

        StepVerifier.create(service.deleteTask(99L))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `getTasks returns paged response with status filter`() {
        whenever(repository.findAll(0, 10, TaskStatus.NEW)).thenReturn(listOf(task))
        whenever(repository.count(TaskStatus.NEW)).thenReturn(1L)

        StepVerifier.create(service.getTasks(TaskPageRequest(page = 0, size = 10, status = TaskStatus.NEW)))
            .expectNextMatches { it.totalElements == 1L && it.totalPages == 1 && it.content.size == 1 }
            .verifyComplete()
    }

    @Test
    fun `getTasks returns paged response without filter`() {
        whenever(repository.findAll(0, 10, null)).thenReturn(listOf(task))
        whenever(repository.count(null)).thenReturn(1L)

        StepVerifier.create(service.getTasks(TaskPageRequest(page = 0, size = 10)))
            .expectNextMatches { it.totalElements == 1L && it.page == 0 && it.size == 10 }
            .verifyComplete()
    }

    @Test
    fun `getTasks returns empty page when no tasks exist`() {
        whenever(repository.findAll(0, 10, null)).thenReturn(emptyList())
        whenever(repository.count(null)).thenReturn(0L)

        StepVerifier.create(service.getTasks(TaskPageRequest(page = 0, size = 10)))
            .expectNextMatches { it.totalElements == 0L && it.totalPages == 0 && it.content.isEmpty() }
            .verifyComplete()
    }
}
