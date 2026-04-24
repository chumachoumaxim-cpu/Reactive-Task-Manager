package org.chumachou.taskmanager.repository

import org.chumachou.taskmanager.model.Task
import org.chumachou.taskmanager.model.TaskStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.OffsetDateTime

/**
 * Слой доступа к данным для сущности [Task].
 *
 * Использует [JdbcClient] с именованными параметрами — пользовательский ввод
 * всегда передаётся как параметр, никогда не интерполируется в SQL-строку,
 * что исключает SQL-инъекции.
 */
@Repository
class TaskRepository(private val jdbcClient: JdbcClient) {


    private object Sql {
        const val INSERT = """
            INSERT INTO tasks (title, description, status, created_at, updated_at)
            VALUES (:title, :description, 'NEW', NOW(), NOW())
        """
        const val SELECT_BY_ID = "SELECT * FROM tasks WHERE id = :id"
        const val SELECT_ALL =
            "SELECT * FROM tasks ORDER BY created_at DESC LIMIT :size OFFSET :offset"
        const val SELECT_BY_STATUS =
            "SELECT * FROM tasks WHERE status = :status::task_status ORDER BY created_at DESC LIMIT :size OFFSET :offset"
        const val COUNT_ALL = "SELECT COUNT(*) FROM tasks"
        const val COUNT_BY_STATUS =
            "SELECT COUNT(*) FROM tasks WHERE status = :status::task_status"
        const val UPDATE_STATUS =
            "UPDATE tasks SET status = :status::task_status, updated_at = NOW() WHERE id = :id"
        const val DELETE_BY_ID = "DELETE FROM tasks WHERE id = :id"
    }


    /**
     * Преобразует одну строку [ResultSet] в объект [Task].
     * Определён как extension-функция, чтобы маппинг находился рядом с запросами.
     */
    private fun ResultSet.toTask() = Task(
        id = getLong("id"),
        title = getString("title"),
        description = getString("description"),
        status = TaskStatus.valueOf(getString("status")),
        createdAt = getObject("created_at", OffsetDateTime::class.java),
        updatedAt = getObject("updated_at", OffsetDateTime::class.java),
    )


    /**
     * Вставляет новую задачу со статусом NEW и возвращает сохранённую сущность.
     *
     * [GeneratedKeyHolder] перехватывает автосгенерированный `id` из INSERT,
     * чтобы сразу вернуть полную строку из БД.
     */
    fun save(title: String, description: String?): Task {
        val keyHolder = GeneratedKeyHolder()
        jdbcClient.sql(Sql.INSERT)
            .param("title", title)
            .param("description", description)
            .update(keyHolder)
        val id = requireNotNull(keyHolder.keys?.get("id") as? Long) {
            "Не удалось получить сгенерированный id после INSERT"
        }
        return findById(id) ?: error("Задача с id=$id не найдена после INSERT")
    }

    /** Возвращает задачу по [id] или `null`, если она не существует. */
    fun findById(id: Long): Task? =
        jdbcClient.sql(Sql.SELECT_BY_ID)
            .param("id", id)
            .query { rs, _ -> rs.toTask() }
            .list()
            .firstOrNull()

    /**
     * Возвращает страницу задач, отсортированных по [createdAt] по убыванию.
     *
     * При передаче [status] запрос использует составной индекс
     * `idx_tasks_status_created_at` для эффективной фильтрации и сортировки.
     */
    fun findAll(page: Int, size: Int, status: TaskStatus?): List<Task> {
        val offset = page * size
        return if (status != null) {
            jdbcClient.sql(Sql.SELECT_BY_STATUS)
                .param("status", status.name)
                .param("size", size)
                .param("offset", offset)
                .query { rs, _ -> rs.toTask() }
                .list()
        } else {
            jdbcClient.sql(Sql.SELECT_ALL)
                .param("size", size)
                .param("offset", offset)
                .query { rs, _ -> rs.toTask() }
                .list()
        }
    }

    /** Возвращает общее количество задач, опционально отфильтрованных по [status]. */
    fun count(status: TaskStatus?): Long =
        if (status != null) {
            jdbcClient.sql(Sql.COUNT_BY_STATUS)
                .param("status", status.name)
                .query(Long::class.java)
                .single()
        } else {
            jdbcClient.sql(Sql.COUNT_ALL)
                .query(Long::class.java)
                .single()
        }

    /**
     * Обновляет статус задачи и обновляет [Task.updatedAt] через `NOW()`.
     *
     * Возвращает обновлённую [Task] или `null`, если строка с данным [id] не найдена.
     */
    fun updateStatus(id: Long, status: TaskStatus): Task? {
        val affected = jdbcClient.sql(Sql.UPDATE_STATUS)
            .param("status", status.name)
            .param("id", id)
            .update()
        return if (affected > 0) findById(id) else null
    }

    /**
     * Удаляет задачу по [id].
     *
     * @return `true` если строка была удалена, `false` если задача не существовала.
     */
    fun deleteById(id: Long): Boolean =
        jdbcClient.sql(Sql.DELETE_BY_ID)
            .param("id", id)
            .update() > 0
}
