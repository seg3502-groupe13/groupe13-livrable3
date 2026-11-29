package infrastructure.web

import application.dtos.queries.ApproveOrganizerQuery
import application.dtos.queries.OrganizerCertificationQuery
import application.dtos.queries.PersonalProfileQuery
import application.dtos.queries.RegisterHikerQuery
import application.dtos.queries.UpdateHikerProfileQuery
import application.dtos.queries.UpdateMembershipStatusQuery
import application.services.CurrentSession
import application.usecases.HikerManagementView
import application.usecases.HikerProfileView
import application.usecases.HikerViews
import application.usecases.RegisterHiker
import application.usecases.UpdateHiker
import application.usecases.requireAccount
import domain.hikers.MembershipStatus
import infrastructure.config.CommandRunner
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

data class NewRecord(val id: String)
data class MembershipRequest(val status: MembershipStatus)

@RestController
@RequestMapping("/api/hikers")
class HikersController(
    private val registerHiker: RegisterHiker,
    private val updateHiker: UpdateHiker,
    private val views: HikerViews,
    private val session: CurrentSession,
    private val commands: CommandRunner,
) {
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@RequestBody query: RegisterHikerQuery): NewRecord = commands.write {
        NewRecord(registerHiker.registerHiker(query))
    }

    @GetMapping("/me")
    fun ownProfile(): HikerProfileView = commands.read(views::ownProfile)

    @PutMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateProfile(@RequestBody profile: PersonalProfileQuery) = commands.write {
        val account = session.requireAccount()
        updateHiker.updateHikerProfile(UpdateHikerProfileQuery(account.accountId, profile))
    }

    @GetMapping
    fun list(): List<HikerManagementView> = commands.read(views::list)

    @PutMapping("/{id}/membership")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateMembership(@PathVariable id: String, @RequestBody request: MembershipRequest) = commands.write {
        updateHiker.updateMembershipStatus(UpdateMembershipStatusQuery(id, request.status))
    }

    @PutMapping("/{id}/certification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun approve(@PathVariable id: String, @RequestBody certification: OrganizerCertificationQuery) = commands.write {
        updateHiker.approveOrganizer(ApproveOrganizerQuery(id, certification))
    }
}
