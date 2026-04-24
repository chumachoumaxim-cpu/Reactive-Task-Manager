package org.chumachou.taskmanager.model

import java.time.OffsetDateTime

/**
 * Основная доменная сущность — задача.
 *
 * Временные метки хранятся как [OffsetDateTime] (TIMESTAMP WITH TIME ZONE в PostgreSQL),
 * чтобы избежать ошибок, связанных с часовыми поясами при смене региона сервера или БД.
 */
data class Task(
    val id: Long,
    val title: String,
    val description: String?,
    val status: TaskStatus,
    val createdAt: OffsetDateTime,
    /** Обновляется базой данных при каждом изменении статуса через NOW(). */
    val updatedAt: OffsetDateTime,
)
