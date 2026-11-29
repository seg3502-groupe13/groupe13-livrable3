package infrastructure.security

import application.services.CurrentSession
import application.services.SessionLifecycle
import domain.identity.SessionAccount
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.stereotype.Component

@Component
class ServletSession(
    private val request: HttpServletRequest,
    private val response: HttpServletResponse,
    private val contexts: HttpSessionSecurityContextRepository,
    private val csrf: CookieCsrfTokenRepository,
) : CurrentSession, SessionLifecycle {
    override fun account(): SessionAccount? =
        SecurityContextHolder.getContext().authentication?.principal as? SessionAccount

    override fun start(account: SessionAccount) {
        if (request.getSession(false) != null) request.changeSessionId()
        val roles = if (account.isAdministrator) listOf(SimpleGrantedAuthority("ROLE_ADMIN")) else emptyList()
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = UsernamePasswordAuthenticationToken.authenticated(account, null, roles)
        SecurityContextHolder.setContext(context)
        contexts.saveContext(context, request, response)
        refreshCsrfCookie()
    }

    override fun end() {
        SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().authentication)
        refreshCsrfCookie()
    }

    private fun refreshCsrfCookie() {
        csrf.saveToken(csrf.generateToken(request), request, response)
    }
}
