package org.chumachou.taskmanager.service

import org.chumachou.taskmanager.dto.request.CreateTaskRequest
import org.chumachou.taskmanager.dto.request.TaskPageRequest
import org.chumachou.taskmanager.dto.request.UpdateStatusRequest
import org.chumachou.taskmanager.dto.response.PageResponse
import org.chumachou.taskmanager.dto.response.TaskResponse
import reactor.core.publisher.Mono

/**
 * Контракт бизнес-логики для управления задачами.
 *
 * Все методы возвращают реактивные типы ([Mono])
 */
interface TaskService {

    /** Создаёт новую задачу и возвращает сохранённое представление. */
    fun createTask(request: CreateTaskRequest): Mono<TaskResponse>

    /**
     * Находит задачу по [id].
     *
     * @throws [org.chumachou.taskmanager.exception.TaskNotFoundException] если задача с данным id не существует.
     */
    fun getTaskById(id: Long): Mono<TaskResponse>

    /**
     * Возвращает постраничный, опционально отфильтрованный список задач,
     * отсортированных по дате создания по убыванию.
     *
     * Границы пагинации валидируются на уровне контроллера до вызова этого метода.
     */
    fun getTasks(pageRequest: TaskPageRequest): Mono<PageResponse<TaskResponse>>

    /**
     * Обновляет статус существующей задачи.
     *
     * @throws [org.chumachou.taskmanager.exception.TaskNotFoundException] если задача с данным id не существует.
     */
    fun updateStatus(id: Long, request: UpdateStatusRequest): Mono<TaskResponse>

    /**
     * Удаляет задачу по [id].
     *
     * @throws [org.chumachou.taskmanager.exception.TaskNotFoundException] если задача с данным id не существует.
     */
    fun deleteTask(id: Long): Mono<Void>
}
