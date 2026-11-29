package infrastructure.web

import application.usecases.LoginQuery
import application.usecases.SessionCommands
import application.usecases.SessionView
import com.fasterxml.jackson.databind.node.NullNode
import org.springframework.http.HttpStatus
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/session")
class SessionController(private val sessions: SessionCommands) {
    @GetMapping
    fun current(csrf: CsrfToken): Any {
        csrf.token
        return sessions.current() ?: NullNode.instance
    }

    @PostMapping
    fun login(@RequestBody query: LoginQuery): SessionView = sessions.login(query)

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout() = sessions.logout()
}
