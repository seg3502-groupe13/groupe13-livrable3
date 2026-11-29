package infrastructure.web

import application.dtos.queries.CancelSignUpQuery
import application.usecases.CancelSignUp
import application.usecases.HikeRegistrationView
import application.usecases.HikeRegistrationsView
import infrastructure.config.CommandRunner
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/registrations")
class RegistrationsController(
    private val views: HikeRegistrationsView,
    private val cancelSignUp: CancelSignUp,
    private val commands: CommandRunner,
) {
    @GetMapping("/me")
    fun ownRegistrations(): List<HikeRegistrationView> = commands.read(views::ownRegistrations)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(@PathVariable id: String) = commands.write { cancelSignUp.cancelSignUp(CancelSignUpQuery(id)) }
}
