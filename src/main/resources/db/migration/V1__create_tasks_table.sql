CREATE TYPE task_status AS ENUM ('NEW', 'IN_PROGRESS', 'DONE', 'CANCELLED');

CREATE TABLE tasks (
    id          BIGSERIAL                   PRIMARY KEY,
    title       VARCHAR(100)                NOT NULL,
    description VARCHAR(2000),
    status      task_status                 NOT NULL DEFAULT 'NEW',
    created_at  TIMESTAMP WITH TIME ZONE    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE    NOT NULL DEFAULT NOW(),

    CONSTRAINT tasks_title_min_length CHECK (LENGTH(TRIM(title)) >= 3)
);

-- Index for filtering by status (used in GET /api/tasks?status=...)
CREATE INDEX idx_tasks_status ON tasks (status);

-- Index for sorting by created_at DESC (used in all list queries)
CREATE INDEX idx_tasks_created_at ON tasks (created_at DESC);

-- Composite index for the most common query: filter by status + sort by created_at
CREATE INDEX idx_tasks_status_created_at ON tasks (status, created_at DESC);
