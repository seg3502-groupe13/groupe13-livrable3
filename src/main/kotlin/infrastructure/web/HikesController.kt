package infrastructure.web

import application.dtos.queries.BrowseHikesQuery
import application.dtos.queries.CancelHikeQuery
import application.dtos.queries.CreateHikeQuery
import application.dtos.queries.SignUpForHikeQuery
import application.dtos.responses.BrowseHikesResponse
import application.dtos.responses.PublicHikeResponse
import application.dtos.responses.SignUpForHikeResponse
import application.services.CurrentSession
import application.usecases.CancelHike
import application.usecases.CreateHike
import application.usecases.SignUpForHike
import application.usecases.implementation.BrowseHikesImplementation
import domain.hikes.HikeDifficulty
import infrastructure.config.CommandRunner
import org.springframework.beans.factory.annotation.Value
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

data class CancellationRequest(val reason: String)
data class ManagedHikesResponse(val hikes: List<PublicHikeResponse>, val schedulerEnabled: Boolean)

@RestController
@RequestMapping("/api/hikes")
class HikesController(
    private val browseHikes: BrowseHikesImplementation,
    private val createHike: CreateHike,
    private val cancelHike: CancelHike,
    private val signUp: SignUpForHike,
    private val session: CurrentSession,
    private val commands: CommandRunner,
    @Value("\${car.demo.enabled:false}") private val demoEnabled: Boolean,
) {
    @GetMapping
    fun browse(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam(required = false) difficulty: HikeDifficulty?,
    ): BrowseHikesResponse = commands.read { browseHikes.browseHikes(BrowseHikesQuery(trailName, date, difficulty)) }

    @GetMapping("/manage")
    fun manage(): ManagedHikesResponse = commands.read {
        val hikes = browseHikes.managedHikes().hikes
        ManagedHikesResponse(hikes, demoEnabled && session.account()?.isAdministrator == true)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@RequestBody query: CreateHikeQuery): NewRecord =
        commands.write { NewRecord(createHike.createHike(query)) }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(@PathVariable id: String, @RequestBody request: CancellationRequest) = commands.write {
        cancelHike.cancelHike(CancelHikeQuery(id, request.reason))
    }

    @PostMapping("/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@PathVariable id: String): SignUpForHikeResponse =
        commands.write { signUp.signUpForHike(SignUpForHikeQuery(id)) }
}
