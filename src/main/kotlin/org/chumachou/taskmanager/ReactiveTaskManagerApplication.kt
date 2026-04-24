package org.chumachou.taskmanager

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class ReactiveTaskManagerApplication

fun main(args: Array<String>) {
    runApplication<ReactiveTaskManagerApplication>(*args)
}
