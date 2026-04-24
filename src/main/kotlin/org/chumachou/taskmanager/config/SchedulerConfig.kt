package org.chumachou.taskmanager.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import reactor.core.scheduler.Scheduler
import reactor.core.scheduler.Schedulers

/**
 * Предоставляет выделенный [Scheduler] для блокирующих JDBC-операций
 */
@Configuration
class SchedulerConfig {

    @Bean
    fun jdbcScheduler(): Scheduler = Schedulers.boundedElastic()
}
