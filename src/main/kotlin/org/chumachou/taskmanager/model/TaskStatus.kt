package org.chumachou.taskmanager.model

/**
 * Жизненный цикл задачи.
 *
 * Допустимые переходы (контролируются на уровне сервиса):
 *
 *   NEW → IN_PROGRESS → DONE
 *   NEW → CANCELLED
 *   IN_PROGRESS → CANCELLED
 *
 * Хранится в PostgreSQL как нативный тип ENUM `task_status`.
 */
enum class TaskStatus {
    NEW,
    IN_PROGRESS,
    DONE,
    CANCELLED,
}
