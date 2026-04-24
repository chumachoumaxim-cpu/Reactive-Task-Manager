package org.chumachou.taskmanager.fixtures

import org.chumachou.taskmanager.dto.response.TaskResponse
import org.chumachou.taskmanager.model.Task
import org.chumachou.taskmanager.model.TaskStatus
import java.time.OffsetDateTime
import java.time.ZoneOffset

object TaskFixtures {

    val FIXED_TIME: OffsetDateTime = OffsetDateTime.of(2026, 3, 26, 12, 0, 0, 0, ZoneOffset.UTC)

    fun task(
        id: Long = 1L,
        title: String = "Prepare report",
        description: String? = "Monthly financial report",
        status: TaskStatus = TaskStatus.NEW,
        createdAt: OffsetDateTime = FIXED_TIME,
        updatedAt: OffsetDateTime = FIXED_TIME,
    ) = Task(id, title, description, status, createdAt, updatedAt)

    fun taskResponse(
        id: Long = 1L,
        title: String = "Prepare report",
        description: String? = "Monthly financial report",
        status: TaskStatus = TaskStatus.NEW,
        createdAt: OffsetDateTime = FIXED_TIME,
        updatedAt: OffsetDateTime = FIXED_TIME,
    ) = TaskResponse(id, title, description, status, createdAt, updatedAt)
}
