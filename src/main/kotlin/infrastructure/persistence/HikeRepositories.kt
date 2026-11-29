package infrastructure.persistence

import domain.hikes.CLUB_ZONE
import domain.hikes.Hike
import domain.hikes.HikeDifficulty
import domain.hikes.HikePlan
import domain.hikes.HikeRepository
import domain.hikes.HikeStatus
import domain.hikes.HikeStatusChange
import domain.notifications.DeliveryStatus
import domain.notifications.MessageContent
import domain.notifications.Notification
import domain.notifications.NotificationKey
import domain.notifications.NotificationKind
import domain.notifications.NotificationRepository
import domain.registrations.Registration
import domain.registrations.RegistrationRepository
import domain.registrations.RegistrationStatus
import domain.reporting.TrailHikeUsage
import domain.reporting.TrailUsageSource
import domain.trails.TrailSnapshot
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Component

@Component
class JdbcHikeRepository(private val jdbc: JdbcTemplate) : HikeRepository {
    private val mapper = RowMapper { row, _ ->
        val id = row.getString("id")
        val plan = HikePlan(row.getString("title"), row.getString("description"), row.instant("start_at"),
            row.getLong("expected_minutes"), row.instant("deadline"), row.getInt("capacity"))
        val trail = TrailSnapshot(row.getString("trail_id"), row.getString("trail_name"),
            HikeDifficulty.valueOf(row.getString("difficulty")), row.getString("meeting_point"))
        val history = jdbc.query(
            "SELECT status, occurred_at, actor_id, reason FROM hike_history WHERE hike_id = ? ORDER BY step",
            { change, _ ->
                HikeStatusChange(HikeStatus.valueOf(change.getString("status")), change.instant("occurred_at"),
                    change.getString("actor_id"), change.getString("reason"))
            }, id,
        )
        Hike(id, row.getString("organizer_id"), plan, trail, row.instant("created_at"), history)
    }

    override fun find(id: String): Hike? = jdbc.query("SELECT * FROM hikes WHERE id = ?", mapper, id).singleOrNull()

    override fun all(): List<Hike> = jdbc.query("SELECT * FROM hikes ORDER BY start_at, id", mapper)

    override fun save(hike: Hike) {
        jdbc.update(
            """
            MERGE INTO hikes (id, organizer_id, title, description, start_at, expected_minutes, deadline, capacity,
                trail_id, trail_name, difficulty, meeting_point, created_at)
            KEY(id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            hike.id, hike.organizerId, hike.title, hike.description, hike.startAt.jdbcTime(),
            hike.expectedDurationMinutes, hike.registrationDeadline.jdbcTime(), hike.capacity,
            hike.trailId, hike.trailName, hike.difficulty.name, hike.meetingPoint, hike.createdAt.jdbcTime(),
        )
        jdbc.batchUpdate(
            """
            MERGE INTO hike_history (hike_id, step, status, occurred_at, actor_id, reason)
            KEY(hike_id, step) VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            hike.history.mapIndexed { step, change ->
                arrayOf<Any?>(hike.id, step, change.status.name, change.occurredAt.jdbcTime(), change.actorId, change.reason)
            },
        )
    }
}

@Component
class JdbcRegistrationRepository(private val jdbc: JdbcTemplate) : RegistrationRepository {
    private val mapper = RowMapper { row, _ ->
        Registration(row.getString("id"), row.getString("hike_id"), row.getString("hiker_id"),
            RegistrationStatus.valueOf(row.getString("status")), row.instant("registered_at"))
    }

    override fun find(id: String): Registration? =
        jdbc.query("SELECT * FROM registrations WHERE id = ?", mapper, id).singleOrNull()

    override fun findByHike(hikeId: String): List<Registration> =
        jdbc.query("SELECT * FROM registrations WHERE hike_id = ? ORDER BY created_order", mapper, hikeId)

    override fun findByHiker(hikerId: String): List<Registration> =
        jdbc.query("SELECT * FROM registrations WHERE hiker_id = ? ORDER BY created_order", mapper, hikerId)

    override fun save(registration: Registration) {
        val updated = jdbc.update("UPDATE registrations SET status = ? WHERE id = ?",
            registration.status.name, registration.id)
        if (updated == 0) {
            jdbc.update(
                "INSERT INTO registrations (id, hike_id, hiker_id, status, registered_at) VALUES (?, ?, ?, ?, ?)",
                registration.id, registration.hikeId, registration.hikerId, registration.status.name,
                registration.registeredAt.jdbcTime(),
            )
        }
    }
}

@Component
class JdbcNotificationRepository(private val jdbc: JdbcTemplate) : NotificationRepository {
    private val mapper = RowMapper { row, _ ->
        val key = NotificationKey(NotificationKind.valueOf(row.getString("kind")), row.getString("hike_id"),
            row.getString("hiker_id"), row.getString("registration_key").ifEmpty { null })
        val content = MessageContent(row.getString("recipient"), row.getString("subject"), row.getString("body"))
        Notification(row.getString("id"), key, content, DeliveryStatus.valueOf(row.getString("status")))
    }

    override fun find(key: NotificationKey): Notification? = jdbc.query(
        "SELECT * FROM notifications WHERE kind = ? AND hike_id = ? AND hiker_id = ? AND registration_key = ?",
        mapper, key.kind.name, key.hikeId, key.hikerId, key.registrationId.orEmpty(),
    ).singleOrNull()

    override fun pending(): List<Notification> =
        jdbc.query("SELECT * FROM notifications WHERE status = 'PENDING' ORDER BY id", mapper)

    override fun save(notification: Notification) {
        val key = notification.key
        val content = notification.content
        jdbc.update(
            """
            MERGE INTO notifications (id, kind, hike_id, hiker_id, registration_key, recipient, subject, body, status)
            KEY(id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            notification.id, key.kind.name, key.hikeId, key.hikerId, key.registrationId.orEmpty(),
            content.recipientEmail, content.subject, content.body, notification.status.name,
        )
    }
}

@Component
class JdbcTrailUsageSource(private val jdbc: JdbcTemplate) : TrailUsageSource {
    override fun forTrail(trailId: String): List<TrailHikeUsage> = jdbc.query(
        """
        SELECT h.start_at,
            (SELECT hh.status FROM hike_history hh WHERE hh.hike_id = h.id ORDER BY hh.step DESC LIMIT 1) AS status,
            (SELECT COUNT(*) FROM registrations r WHERE r.hike_id = h.id AND r.status = 'CONFIRMED') AS participants
        FROM hikes h WHERE h.trail_id = ?
        """.trimIndent(),
        { row, _ -> TrailHikeUsage(row.instant("start_at").atZone(CLUB_ZONE).toLocalDate(),
            row.getString("status") == HikeStatus.CANCELLED.name, row.getInt("participants")) },
        trailId,
    )
}
