package application.usecases

import application.services.CurrentSession
import application.services.PasswordVerifier
import application.services.SessionLifecycle
import domain.hikers.HikersFacade
import domain.hikes.CLUB_ZONE
import domain.identity.IdentityFacade
import domain.identity.SessionAccount
import java.time.Clock

data class LoginQuery(val email: String, val password: String)

data class SessionView(
    val accountId: String,
    val isAdministrator: Boolean,
    val isOrganizer: Boolean,
    val isHiker: Boolean,
)

class InvalidCredentials : RuntimeException("Le courriel ou le mot de passe est incorrect.")

class SessionCommands(
    private val identity: IdentityFacade,
    private val hikers: HikersFacade,
    private val verifier: PasswordVerifier,
    private val session: CurrentSession,
    private val lifecycle: SessionLifecycle,
    private val clock: Clock,
) {
    fun current(): SessionView? = session.account()?.let(::view)

    fun login(query: LoginQuery): SessionView {
        if (query.password.length > 4096) throw InvalidCredentials()
        val account = identity.findByEmail(query.email)
        val valid = verifier.matches(query.password, account?.credential)
        if (account == null || !valid) throw InvalidCredentials()

        val principal = SessionAccount(account.id, account.isAdministrator)
        val sessionView = view(principal)
        lifecycle.start(principal)
        return sessionView
    }

    fun logout() = lifecycle.end()

    private fun view(account: SessionAccount): SessionView {
        val hiker = hikers.find(account.accountId)
        val today = clock.instant().atZone(CLUB_ZONE).toLocalDate()
        val canOrganize = hiker?.organizerCertification?.let { it.expiresOn >= today } ?: false
        return SessionView(account.accountId, account.isAdministrator, canOrganize, hiker != null)
    }
}
