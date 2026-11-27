package application.usecases

import application.services.CurrentSession
import domain.hikes.HikesFacade
import domain.registrations.RegistrationStatus
import domain.registrations.RegistrationsFacade
import java.time.Clock

data class HikeRegistrationView(
    val registrationId: String,
    val hikeId: String,
    val hikeTitle: String,
    val status: RegistrationStatus,
    val waitingListPosition: Int?,
    val canCancel: Boolean,
)

class HikeRegistrationsView(
    private val session: CurrentSession,
    private val hikes: HikesFacade,
    private val registrations: RegistrationsFacade,
    private val clock: Clock,
) {
    fun ownRegistrations(): List<HikeRegistrationView> {
        val account = session.requireAccount()
        val now = clock.instant()
        return registrations.forHiker(account.accountId).sortedByDescending { it.registeredAt }.map { registration ->
            val hike = checkNotNull(hikes.find(registration.hikeId))
            val position = if (registration.status == RegistrationStatus.WAITLISTED) {
                registrations.active(hike.id).filter { it.status == RegistrationStatus.WAITLISTED }
                    .indexOf(registration) + 1
            } else {
                null
            }
            HikeRegistrationView(
                registration.id, hike.id, hike.title, registration.status, position,
                registration.status != RegistrationStatus.CANCELLED && hike.isRegistrationOpen(now),
            )
        }
    }
}
