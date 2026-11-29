package infrastructure.web

import application.usecases.implementation.HikeJob
import application.usecases.implementation.HikeMaintenance
import application.usecases.implementation.HikeTask
import infrastructure.config.CommandRunner
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.HttpStatus
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Component
class ScheduledHikeJobs(private val maintenance: HikeMaintenance, private val commands: CommandRunner) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(
        initialDelayString = "\${car.scheduler.delay-ms:30000}",
        fixedDelayString = "\${car.scheduler.delay-ms:30000}",
    )
    fun runDueJobs() {
        val tasks = commands.read(maintenance::dueTasks)
        for (task in tasks) {
            try {
                commands.write { maintenance.execute(task) }
            } catch (failure: RuntimeException) {
                logger.warn("Échec d'une tâche planifiée {} pour {}", task.job, task.hikeId, failure)
            }
        }
        for (notice in commands.read(maintenance::pendingNotices)) {
            if (maintenance.sendNotice(notice)) {
                commands.write { maintenance.confirmNotice(notice) }
            }
        }
    }
}

@RestController
@RequestMapping("/api/scheduler")
@ConditionalOnProperty(name = ["car.demo.enabled"], havingValue = "true")
class SchedulerDemoController(private val maintenance: HikeMaintenance, private val commands: CommandRunner) {
    @PostMapping("/{hikeId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun close(@PathVariable hikeId: String) = commands.write {
        maintenance.runDemo(HikeTask(hikeId, HikeJob.CLOSE))
    }

    @PostMapping("/{hikeId}/reminder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun remind(@PathVariable hikeId: String) = commands.write {
        maintenance.runDemo(HikeTask(hikeId, HikeJob.REMINDER))
    }
}
