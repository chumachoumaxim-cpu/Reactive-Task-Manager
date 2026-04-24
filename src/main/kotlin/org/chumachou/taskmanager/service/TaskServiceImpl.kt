package org.chumachou.taskmanager.service

import org.chumachou.taskmanager.dto.request.CreateTaskRequest
import org.chumachou.taskmanager.dto.request.TaskPageRequest
import org.chumachou.taskmanager.dto.request.UpdateStatusRequest
import org.chumachou.taskmanager.dto.response.PageResponse
import org.chumachou.taskmanager.dto.response.TaskResponse
import org.chumachou.taskmanager.exception.TaskNotFoundException
import org.chumachou.taskmanager.repository.TaskRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Scheduler
import kotlin.math.ceil

/**
 * Реализация [TaskService] по умолчанию.
 */
@Service
class TaskServiceImpl(
    private val taskRepository: TaskRepository,
    private val jdbcScheduler: Scheduler,
) : TaskService {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun createTask(request: CreateTaskRequest): Mono<TaskResponse> =
        Mono.fromCallable {
            // Логируем только длину заголовка — никогда не логируем пользовательский ввод (защита от log injection)
            log.debug("Создание задачи: titleLength={}", request.title.length)
            val task = taskRepository.save(request.title, request.description)
            log.info("Задача создана: id={}", task.id)
            task
        }
            .map(TaskResponse::from)
            .subscribeOn(jdbcScheduler)

    override fun getTaskById(id: Long): Mono<TaskResponse> =
        Mono.fromCallable {
            log.debug("Получение задачи: id={}", id)
            // null означает, что строка не найдена → 404
            taskRepository.findById(id) ?: throw TaskNotFoundException(id)
        }
            .map(TaskResponse::from)
            .subscribeOn(jdbcScheduler)

    override fun getTasks(pageRequest: TaskPageRequest): Mono<PageResponse<TaskResponse>> =
        Mono.fromCallable {
            log.debug(
                "Получение списка задач: page={}, size={}, status={}",
                pageRequest.page, pageRequest.size, pageRequest.status,
            )
            val tasks = taskRepository.findAll(pageRequest.page, pageRequest.size, pageRequest.status)
            val total = taskRepository.count(pageRequest.status)
            log.debug("Получено {} задач, всего={}", tasks.size, total)

            PageResponse(
                content = tasks.map(TaskResponse::from),
                page = pageRequest.page,
                size = pageRequest.size,
                totalElements = total,
                // ceil гарантирует, что неполная последняя страница считается как полная
                totalPages = if (total == 0L) 0 else ceil(total.toDouble() / pageRequest.size).toInt(),
            )
        }.subscribeOn(jdbcScheduler)

    override fun updateStatus(id: Long, request: UpdateStatusRequest): Mono<TaskResponse> =
        Mono.fromCallable {
            log.debug("Обновление статуса задачи: id={}, newStatus={}", id, request.status)
            // updateStatus возвращает null, если строка не найдена → задача не существует
            val task = taskRepository.updateStatus(id, request.status) ?: throw TaskNotFoundException(id)
            log.info("Статус задачи обновлён: id={}, status={}", task.id, task.status)
            task
        }
            .map(TaskResponse::from)
            .subscribeOn(jdbcScheduler)

    override fun deleteTask(id: Long): Mono<Void> =
        Mono.fromCallable {
            log.debug("Удаление задачи: id={}", id)
            // deleteById возвращает false, если строка не была удалена → задача не существует
            if (!taskRepository.deleteById(id)) throw TaskNotFoundException(id)
            log.info("Задача удалена: id={}", id)
        }
            .then() // отбрасываем Unit и завершаем как Mono<Void>
            .subscribeOn(jdbcScheduler)
}
