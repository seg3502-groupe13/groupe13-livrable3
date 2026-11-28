package application.usecases.implementation

import application.dtos.queries.BrowseHikesQuery
import application.dtos.responses.BrowseHikesResponse
import application.dtos.responses.PublicHikeResponse
import application.services.CurrentSession
import application.usecases.BrowseHikes
import application.usecases.requireAccount
import domain.hikers.HikersFacade
import domain.hikers.SkillLevel
import domain.hikes.CLUB_ZONE
import domain.hikes.Hike
import domain.hikes.HikeStatus
import domain.hikes.HikesFacade
import domain.hikes.isSuitableFor
import domain.registrations.RegistrationsFacade
import java.time.Clock

class BrowseHikesImplementation(
    private val session: CurrentSession,
    private val hikes: HikesFacade,
    private val hikers: HikersFacade,
    private val registrations: RegistrationsFacade,
    private val clock: Clock,
) : BrowseHikes {
    override fun browseHikes(query: BrowseHikesQuery): BrowseHikesResponse {
        val now = clock.instant()
        val skill = session.account()?.let { hikers.find(it.accountId)?.skillLevel }
        val trailName = query.trailName?.trim()
        val results = hikes.all().asSequence()
            .filter { it.isRegistrationOpen(now) }
            .filter { trailName == null || it.trailName.contains(trailName, ignoreCase = true) }
            .filter { query.date == null || it.startAt.atZone(CLUB_ZONE).toLocalDate() == query.date }
            .filter { query.difficulty == null || it.difficulty == query.difficulty }
        return views(results, skill)
    }

    fun managedHikes(): BrowseHikesResponse {
        val account = session.requireAccount()
        val now = clock.instant()
        val skill = hikers.find(account.accountId)?.skillLevel
        val results = hikes.all().asSequence()
            .filter { account.isAdministrator || it.organizerId == account.accountId }
            .filter { it.startAt.isAfter(now) && it.status != HikeStatus.CANCELLED }
        return views(results, skill)
    }

    private fun views(results: Sequence<Hike>, skill: SkillLevel?) = BrowseHikesResponse(
        results.sortedWith(compareBy({ it.startAt }, { it.id })).map { hike ->
            val organizer = checkNotNull(hikers.find(hike.organizerId)) { "Organisateur introuvable." }
            val confirmed = registrations.confirmedCount(hike.id)
            PublicHikeResponse(
                hikeId = hike.id,
                title = hike.title,
                description = hike.description,
                trailId = hike.trailId,
                trailName = hike.trailName,
                difficulty = hike.difficulty,
                startsAt = hike.startAt,
                expectedDurationMinutes = hike.expectedDurationMinutes,
                registrationDeadline = hike.registrationDeadline,
                capacity = hike.capacity,
                remainingPlaces = (hike.capacity - confirmed).coerceAtLeast(0),
                status = hike.status,
                organizerDisplayName = organizer.name,
                startingPoint = hike.meetingPoint,
                matchesMySkill = skill?.let(hike.difficulty::isSuitableFor),
            )
        }.toList(),
    )
}
