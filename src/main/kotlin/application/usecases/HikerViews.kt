package application.usecases

import application.dtos.queries.AddressQuery
import application.dtos.queries.EmergencyContactQuery
import application.dtos.queries.OrganizerCertificationQuery
import application.dtos.queries.PersonalProfileQuery
import application.services.CurrentSession
import domain.hikers.HikersFacade
import domain.hikers.MembershipStatus
import domain.hikers.OrganizerCertification
import domain.shared.DomainRejection
import java.time.LocalDate

data class HikerProfileView(
    val id: String,
    val email: String,
    val dateOfBirth: LocalDate,
    val profile: PersonalProfileQuery,
    val membershipStatus: MembershipStatus,
    val organizerCertification: OrganizerCertificationQuery?,
)

data class HikerManagementView(
    val id: String,
    val name: String,
    val membershipStatus: MembershipStatus,
    val organizerCertification: OrganizerCertificationQuery?,
)

class HikerViews(private val session: CurrentSession, private val hikers: HikersFacade) {
    fun ownProfile(): HikerProfileView {
        val account = session.requireAccount()
        val hiker = hikers.find(account.accountId) ?: throw DomainRejection("Profil de randonneur introuvable.")
        val profile = with(hiker.profile) {
            PersonalProfileQuery(
                firstName, lastName, phone,
                with(address) { AddressQuery(street, city, province, postalCode, country) },
                with(emergencyContact) { EmergencyContactQuery(name, phone) },
                skillLevel,
            )
        }
        return HikerProfileView(
            hiker.id, hiker.email, hiker.dateOfBirth, profile, hiker.membershipStatus,
            hiker.organizerCertification?.toView(),
        )
    }

    fun list(): List<HikerManagementView> {
        session.requireAdministrator()
        return hikers.all().sortedBy { it.name }.map {
            HikerManagementView(it.id, it.name, it.membershipStatus, it.organizerCertification?.toView())
        }
    }

    private fun OrganizerCertification.toView() = OrganizerCertificationQuery(
        certificateNumber, issuedOn, expiresOn, maximumDifficulty,
    )
}
