package application.usecases.implementation

import application.services.EmailService
import domain.hikes.HikeStatus
import domain.hikes.HikesFacade
import domain.notifications.Notification
import domain.notifications.NotificationsFacade
import domain.shared.DomainRejection
import java.time.Clock
import java.time.Duration
import java.time.Instant

enum class HikeJob { CLOSE, REMINDER }

data class HikeTask(val hikeId: String, val job: HikeJob)

class HikeMaintenance(
    private val hikes: HikesFacade,
    private val close: CloseHikeImplementation,
    private val reminder: SendHikeReminderImplementation,
    private val notifications: NotificationsFacade,
    private val email: EmailService,
    private val clock: Clock,
) {
    fun dueTasks(): List<HikeTask> {
        val now = clock.instant()
        return buildList {
            for (hike in hikes.all()) {
                if (hike.status == HikeStatus.CANCELLED || !hike.startAt.isAfter(now)) continue
                if ((hike.status == HikeStatus.OPEN || hike.status == HikeStatus.FULL) && now >= hike.registrationDeadline) {
                    add(HikeTask(hike.id, HikeJob.CLOSE))
                }
                if (now >= reminderDue(hike.startAt)) add(HikeTask(hike.id, HikeJob.REMINDER))
            }
        }
    }

    fun execute(task: HikeTask) = run(task, clock.instant())

    fun runDemo(task: HikeTask) {
        val hike = hikes.find(task.hikeId) ?: throw DomainRejection("Randonnée introuvable.")
        val now = clock.instant()
        if (!hike.startAt.isAfter(now) || hike.status == HikeStatus.CANCELLED) {
            throw DomainRejection("Cette randonnée doit être à venir et non annulée.")
        }
        val triggerAt = when (task.job) {
            HikeJob.CLOSE -> hike.registrationDeadline
            HikeJob.REMINDER -> reminderDue(hike.startAt)
        }
        run(task, maxOf(now, triggerAt))
    }

    fun pendingNotices(): List<Notification> = notifications.pendingNotices()

    fun sendNotice(notification: Notification): Boolean = email.send(notification)

    fun confirmNotice(notification: Notification) = notifications.recordSent(notification, clock.instant())

    private fun run(task: HikeTask, now: Instant) = when (task.job) {
        HikeJob.CLOSE -> close.closeAt(task.hikeId, now)
        HikeJob.REMINDER -> reminder.sendAt(task.hikeId, now)
    }

    private fun reminderDue(startAt: Instant): Instant = startAt.minus(Duration.ofHours(24))
}
