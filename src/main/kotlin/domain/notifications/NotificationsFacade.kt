package domain.notifications

import domain.hikers.Hiker
import domain.hikes.CLUB_ZONE
import domain.hikes.Hike
import domain.shared.DomainEventEmitter
import java.time.Instant
import java.time.format.DateTimeFormatter

enum class Precipitation { NONE, RAIN, SNOW }

fun interface NotificationDelivery {
    fun send(notification: Notification): Boolean
}

class NotificationsFacade(
    private val repository: NotificationRepository,
    private val factory: NotificationFactory,
    private val delivery: NotificationDelivery,
    private val events: DomainEventEmitter,
    private val sendNoticesImmediately: Boolean = true,
) {
    fun signUp(hike: Hike, hiker: Hiker, registrationId: String, waitingListPosition: Int?, now: Instant) {
        if (waitingListPosition == null) {
            notify(NotificationKind.CONFIRMATION, hike, hiker, registrationId, "Inscription confirmée",
                "Votre inscription à ${hike.title} est confirmée.", now)
        } else {
            notify(NotificationKind.WAITLIST, hike, hiker, registrationId, "Liste d'attente",
                "Vous êtes en position $waitingListPosition sur la liste d'attente de ${hike.title}.", now)
        }
    }

    fun promotion(hike: Hike, hiker: Hiker, registrationId: String, now: Instant) {
        notify(NotificationKind.PROMOTION, hike, hiker, registrationId, "Place confirmée",
            "Une place s'est libérée pour ${hike.title}. Votre inscription est confirmée.", now)
    }

    fun cancellation(hike: Hike, hiker: Hiker, registrationId: String, reason: String, now: Instant) {
        notify(NotificationKind.HIKE_CANCELLATION, hike, hiker, registrationId, "Randonnée annulée",
            "La randonnée ${hike.title} est annulée. Motif : $reason", now)
    }

    fun reminder(hike: Hike, hiker: Hiker, precipitation: Precipitation?, now: Instant) {
        val start = hike.startAt.atZone(CLUB_ZONE)
        val warning = when (precipitation) {
            Precipitation.RAIN -> "\nAvertissement météo : pluie prévue."
            Precipitation.SNOW -> "\nAvertissement météo : neige prévue."
            else -> ""
        }
        val body = "${hike.title} débute le ${start.toLocalDate()} à ${start.format(DateTimeFormatter.ofPattern("HH:mm"))} " +
            "(heure d'Ottawa-Gatineau). Sentier : ${hike.trailName}. Point de départ : ${hike.meetingPoint}.$warning"
        notify(NotificationKind.REMINDER, hike, hiker, null, "Rappel de randonnée", body, now)
    }

    @Synchronized
    fun reminderNeeded(hikeId: String, hikerId: String): Boolean =
        repository.find(NotificationKey(NotificationKind.REMINDER, hikeId, hikerId, null))?.status != DeliveryStatus.SENT

    @Synchronized
    fun retryPendingNotices(now: Instant) {
        pendingNotices().forEach { deliver(it, now) }
    }

    @Synchronized
    fun pendingNotices(): List<Notification> =
        repository.pending().filter { it.key.kind != NotificationKind.REMINDER }

    @Synchronized
    fun recordSent(notification: Notification, now: Instant) {
        val queued = repository.find(notification.key)
        if (queued?.id == notification.id && queued.status == DeliveryStatus.PENDING) {
            repository.save(queued.copy(status = DeliveryStatus.SENT))
            events.emit(NotificationSent(queued.id, now))
        }
    }

    @Synchronized
    private fun notify(
        kind: NotificationKind,
        hike: Hike,
        hiker: Hiker,
        registrationId: String?,
        subject: String,
        body: String,
        now: Instant,
    ) {
        val key = NotificationKey(kind, hike.id, hiker.id, registrationId)
        val notification = repository.find(key) ?: factory.create(key, MessageContent(hiker.email, subject, body))
            .also {
                repository.save(it)
                events.emit(NotificationQueued(it.id, now))
            }
        if (sendNoticesImmediately || kind == NotificationKind.REMINDER) deliver(notification, now)
    }

    private fun deliver(notification: Notification, now: Instant) {
        if (notification.status == DeliveryStatus.PENDING && delivery.send(notification)) {
            recordSent(notification, now)
        }
    }
}
