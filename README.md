# Reactive Task Manager

REST API сервис для управления задачами на **Kotlin + Spring Boot 3 + WebFlux**. Реализованы: полный CRUD (создание задачи, получение по ID, список с пагинацией и фильтрацией по статусу, обновление статуса, удаление), реактивная обработка через **Project Reactor** (Mono), доступ к данным через **Spring JDBC JdbcClient** с нативным SQL без ORM, схема БД и миграции через **Flyway**, централизованная обработка ошибок с иерархией доменных исключений (sealed class) и структурированным `ErrorResponse` с `traceId` и `path`, валидация входных данных (`@Valid`, `@Positive`, `@Pattern`, `@Size`), защита от SQL-инъекций, log injection и DoS-атак, security headers через **Spring Security 6**, структурированное JSON-логирование с MDC-контекстом через **Logback + Logstash encoder**, мониторинг через **Spring Boot Actuator** с liveness/readiness пробами, документация API через **Swagger UI (OpenAPI 3)**, контейнеризация через **Docker** (multi-stage build) и **Docker Compose** с PostgreSQL, unit-тесты контроллера и сервисного слоя, Postman-коллекция с автоматическими тестами.

---

## Содержание

- [Стек](#стек)
- [Архитектура](#архитектура)
- [Структура проекта](#структура-проекта)
- [API Reference](#api-reference)
- [Модель данных](#модель-данных)
- [Запуск](#запуск)
- [Конфигурация](#конфигурация)
- [Тесты](#тесты)
- [Безопасность](#безопасность)
- [Логирование](#логирование)
- [Мониторинг](#мониторинг)
- [Swagger UI](#swagger-ui)
- [Postman](#postman)

---

## Стек

| Категория        | Технология                              |
|------------------|-----------------------------------------|
| Язык             | Kotlin 2.0 / JVM 21                     |
| Фреймворк        | Spring Boot 3.4 + WebFlux               |
| Реактивность     | Project Reactor (Mono)                  |
| База данных      | PostgreSQL 16                           |
| Доступ к данным  | Spring JDBC JdbcClient + native SQL     |
| Миграции         | Flyway                                  |
| Безопасность     | Spring Security 6                       |
| Мониторинг       | Spring Boot Actuator                    |
| Документация API | SpringDoc OpenAPI 3 + Swagger UI        |
| Логирование      | Logback + Logstash JSON encoder         |
| Контейнеры       | Docker (multi-stage) + Docker Compose   |
| Тесты            | JUnit 5 + Mockito Kotlin + Reactor Test |

---

## Архитектура

```
HTTP Request
     │
     ▼
┌──────────────────────┐
│  RequestLoggingFilter │  traceId → MDC, метод, путь, статус, время
└──────────┬───────────┘
           │
     ▼
┌──────────────────────┐
│    TaskController    │  @Valid, @Positive — валидация на входе
└──────────┬───────────┘
           │  Mono<T>
     ▼
┌──────────────────────┐
│   TaskServiceImpl    │  Mono.fromCallable + subscribeOn(jdbcScheduler)
└──────────┬───────────┘
           │  блокирующий вызов на boundedElastic
     ▼
┌──────────────────────┐
│   TaskRepository     │  JdbcClient + named parameters + native SQL
└──────────┬───────────┘
           │
     ▼
  PostgreSQL
```

JDBC — блокирующий драйвер. Все вызовы репозитория выполняются на `Schedulers.boundedElastic()`, не блокируя event loop. `TaskService` — интерфейс, `TaskServiceImpl` — реализация, легко подменяется в тестах через `Schedulers.immediate()`.

---

## Структура проекта

```
src/
├── main/kotlin/org/chumachou/taskmanager/
│   ├── config/
│   │   ├── OpenApiConfig.kt          # Swagger / OpenAPI метаданные
│   │   ├── RequestLoggingFilter.kt   # MDC traceId, логирование запросов
│   │   ├── SchedulerConfig.kt        # boundedElastic для JDBC
│   │   └── SecurityConfig.kt         # Spring Security, security headers
│   ├── controller/
│   │   └── TaskController.kt
│   ├── dto/
│   │   ├── request/
│   │   │   ├── CreateTaskRequest.kt
│   │   │   ├── UpdateStatusRequest.kt
│   │   │   └── TaskPageRequest.kt
│   │   └── response/
│   │       ├── TaskResponse.kt
│   │       ├── PageResponse.kt
│   │       └── ErrorResponse.kt
│   ├── exception/
│   │   ├── TaskManagerException.kt   # sealed иерархия доменных исключений
│   │   └── GlobalExceptionHandler.kt # @RestControllerAdvice
│   ├── model/
│   │   ├── Task.kt
│   │   └── TaskStatus.kt
│   ├── repository/
│   │   └── TaskRepository.kt
│   └── service/
│       ├── TaskService.kt            # интерфейс
│       └── TaskServiceImpl.kt
├── main/resources/
│   ├── application.yaml
│   ├── application-local.yaml
│   ├── logback-spring.xml
│   └── db/migration/
│       └── V1__create_tasks_table.sql
└── test/
    ├── kotlin/org/chumachou/taskmanager/
    │   ├── controller/TaskControllerTest.kt
    │   ├── service/TaskServiceTest.kt
    │   ├── fixtures/TaskFixtures.kt
    │   └── ReactiveTaskManagerApplicationTests.kt
    └── resources/
        └── application-test.yaml
```

---

## API Reference

Базовый URL: `http://localhost:8080`

### Создать задачу

```http
POST /api/tasks
Content-Type: application/json

{
  "title": "Prepare report",
  "description": "Monthly financial report"
}
```

**Ответ** `201 Created`
```json
{
  "id": 1,
  "title": "Prepare report",
  "description": "Monthly financial report",
  "status": "NEW",
  "createdAt": "2026-03-26T12:00:00Z",
  "updatedAt": "2026-03-26T12:00:00Z"
}
```

---

### Получить список задач

```http
GET /api/tasks?page=0&size=10&status=NEW
```

| Параметр | Тип        | Обязательный | Описание                                          |
|----------|------------|:------------:|---------------------------------------------------|
| `page`   | int        |      +       | Номер страницы (от 0)                             |
| `size`   | int        |      +       | Размер страницы (1–100)                           |
| `status` | TaskStatus |      -       | Фильтр: `NEW`, `IN_PROGRESS`, `DONE`, `CANCELLED` |

Сортировка: `created_at DESC`

**Ответ** `200 OK`
```json
{
  "content": [...],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

---

### Получить задачу по ID

```http
GET /api/tasks/{id}
```

**Ответ** `200 OK` / `404 Not Found`

---

### Обновить статус задачи

```http
PATCH /api/tasks/{id}/status
Content-Type: application/json

{
  "status": "IN_PROGRESS"
}
```

**Ответ** `200 OK` / `404 Not Found` / `422 Unprocessable Entity`

---

### Удалить задачу

```http
DELETE /api/tasks/{id}
```

**Ответ** `204 No Content` / `404 Not Found`

---

### Формат ошибок

Все ошибки возвращаются в едином формате:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Task with id=99 not found",
  "path": "/api/tasks/99",
  "traceId": "550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2026-03-26T12:00:00.000Z"
}
```

Для ошибок валидации добавляется поле `details`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/tasks",
  "traceId": "...",
  "timestamp": "...",
  "details": {
    "title": "Title must be between 3 and 100 characters"
  }
}
```

---

## Модель данных

### Task

| Поле          | Тип                          | Описание                        |
|---------------|------------------------------|---------------------------------|
| `id`          | `Long`                       | Первичный ключ (BIGSERIAL)      |
| `title`       | `String` (3–100 символов)    | Название задачи                 |
| `description` | `String?` (до 2000 символов) | Описание (опционально)          |
| `status`      | `TaskStatus`                 | Текущий статус                  |
| `createdAt`   | `OffsetDateTime`             | Время создания (UTC)            |
| `updatedAt`   | `OffsetDateTime`             | Время последнего обновления     |

### TaskStatus

```
NEW → IN_PROGRESS → DONE
 └──────────────→ CANCELLED
```

---

## Запуск

### Требования

- Docker 24+
- Docker Compose 2.20+

### Через Docker Compose (рекомендуется)

```bash
# 1. Скопировать и заполнить конфигурацию
cp .env.example .env

# 2. Запустить
docker compose up -d

# 3. Проверить статус
docker compose ps
curl http://localhost:8081/actuator/health
```

### Локально (для разработки)

```bash
# Запустить только PostgreSQL
docker compose up postgres -d

# Запустить приложение с локальным профилем
./gradlew bootRun --args='--spring.profiles.active=local'
```

### Сборка Docker-образа

```bash
docker build -t reactive-task-manager:latest .
```

---

## Конфигурация

Все параметры передаются через переменные окружения. Файл `.env.example` содержит полный список.

| Переменная              | Описание                          | Обязательная |
|-------------------------|-----------------------------------|:------------:|
| `DB_URL`                | JDBC URL базы данных              |      +       |
| `DB_USERNAME`           | Пользователь БД (приложение)      |      +       |
| `DB_PASSWORD`           | Пароль пользователя БД            |      +       |
| `FLYWAY_DB_USERNAME`    | Пользователь БД (миграции)        |      +       |
| `FLYWAY_DB_PASSWORD`    | Пароль пользователя миграций      |      +       |
| `SERVER_PORT`           | Порт API                          |   - (8080)   |
| `MANAGEMENT_PORT`       | Порт Actuator                     |   - (8081)   |
| `SPRING_PROFILES_ACTIVE`| Активный профиль                  |   - (prod)   |
| `LOG_LEVEL`             | Уровень логирования приложения    |   - (INFO)   |
| `DB_POOL_SIZE`          | Максимальный размер пула HikariCP |    - (10)    |
| `SWAGGER_ENABLED`       | Включить Swagger UI               |   - (true)   |

### Профили Spring

| Профиль | Назначение                                                        |
|---------|-------------------------------------------------------------------|
| `local` | Разработка: цветные логи, DEBUG, расширенный Actuator             |
| `test`  | Тесты: H2 in-memory, Flyway отключён                              |
| `prod`  | Production: JSON-логи, rolling file, минимальный Actuator         |

---

## Тесты

```bash
# Запустить все тесты
./gradlew test

# С подробным выводом
./gradlew test --info
```

Отчёт: `build/reports/tests/test/index.html`

### Покрытие

| Слой         | Тип теста   | Что проверяется                                                         |
|--------------|-------------|-------------------------------------------------------------------------|
| `Controller` | Unit        | HTTP-статусы, валидация, 404, 422, 503, traceId в ответе, security      |
| `Service`    | Unit        | Бизнес-логика, исключения, пагинация, фильтрация, пустая страница        |
| `Application`| Integration | Загрузка Spring-контекста                                               |

---

## Безопасность

- **SQL-инъекции** — named parameters через `JdbcClient`, пользовательский ввод никогда не интерполируется в SQL
- **Log injection** — user input не логируется напрямую, только метаданные (длина строки, id)
- **DoS через payload** — лимит тела запроса 64KB (`spring.codec.max-in-memory-size`)
- **DoS через пагинацию** — `@Max(100)` на `size`, `@Min(0)` на `page`
- **Валидация path variables** — `@Positive` на всех `id`, отрицательные значения → 400
- **Control characters** — `@Pattern(regexp = "^[^\\p{Cntrl}]*$")` на `title` и `description`
- **Security headers** — `X-Content-Type-Options`, `X-Frame-Options: DENY`, `HSTS`, `Referrer-Policy: no-referrer`, `Permissions-Policy`
- **Утечка деталей** — стектрейсы и внутренние сообщения никогда не попадают в ответ клиенту
- **Credentials** — нет дефолтных значений для паролей, обязательны через env
- **Actuator** — вынесен на отдельный порт (8081), sensitive endpoints закрыты ролью `ACTUATOR_ADMIN`

---

## Логирование

Каждый запрос логируется с:
- `traceId` — из заголовка `X-Trace-Id` или генерируется UUID, прокидывается в response header
- `method`, `path`, `status`, `durationMs` — в MDC, доступны во всех downstream логах
- Уровень: `INFO` для 2xx, `WARN` для 4xx, `ERROR` для 5xx

**Локально** (`local` профиль):
```
2026-03-26 12:00:00.123 INFO  [reactive-task-manager] [abc-123] [reactor-http-nio-3] - [abc-123] <-- POST /api/tasks 201 (45ms)
```

**Production** (JSON):
```json
{
  "timestamp": "2026-03-26T12:00:00.123Z",
  "level": "INFO",
  "message": "[abc-123] <-- POST /api/tasks 201 (45ms)",
  "traceId": "abc-123",
  "method": "POST",
  "path": "/api/tasks",
  "status": "201",
  "durationMs": "45",
  "app": "reactive-task-manager"
}
```

Логи пишутся в `logs/reactive-task-manager.log`.

---

## Мониторинг

Actuator доступен на порту `8081`.

| Endpoint                          | Доступ    | Описание                        |
|-----------------------------------|-----------|---------------------------------|
| `GET /actuator/health`            | Публичный | Общий статус                    |
| `GET /actuator/health/liveness`   | Публичный | Kubernetes liveness probe       |
| `GET /actuator/health/readiness`  | Публичный | Kubernetes readiness probe      |
| `GET /actuator/info`              | Защищён   | Версия, Java, OS                |
| `GET /actuator/metrics`           | Защищён   | Метрики приложения              |
| `GET /actuator/loggers`           | Защищён   | Управление уровнями логирования |

Пример ответа `/actuator/health`:
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "livenessState": { "status": "UP" },
    "readinessState": { "status": "UP" }
  }
}
```

---

## Swagger UI

После запуска документация доступна по адресам:

| URL                                     | Описание                    |
|-----------------------------------------|-----------------------------|
| `http://localhost:8080/swagger-ui.html` | Интерактивная документация  |
| `http://localhost:8080/api-docs`        | OpenAPI JSON спецификация   |

Отключается в production через:
```bash
SWAGGER_ENABLED=false
```

---

## Postman

Коллекция: `postman/reactive-task-manager.postman_collection.json`

**Импорт:** Postman → Import → выбрать файл.

Содержит 16 запросов с автоматическими тестами:
- `taskId` сохраняется после создания задачи и используется во всех последующих запросах
- Покрыты happy path и все error cases (400, 404, 422, 503)
- Отдельная папка для Actuator health проб

| Переменная | Значение по умолчанию        | Описание                  |
|------------|------------------------------|---------------------------|
| `baseUrl`  | `http://localhost:8080`      | Базовый URL API           |
| `taskId`   | _(заполняется автоматически)_| ID созданной задачи       |

---

## Автор

**Chumachou Maxim** — [chumachou.maxim@gmail.com](mailto:chumachou.maxim@gmail.com)
