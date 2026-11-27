package domain.identity

import domain.shared.DomainEventEmitter
import domain.shared.DomainRejection
import java.time.Instant

class IdentityFacade(
    private val accounts: AccountRepository,
    private val factory: AccountFactory,
    private val events: DomainEventEmitter,
) {
    fun findByEmail(email: String): Account? {
        val address = try {
            EmailAddress.from(email)
        } catch (_: DomainRejection) {
            return null
        }
        return accounts.findByEmail(address)
    }

    fun prepareAccount(email: String, hashPassword: () -> PasswordCredential): Account {
        val address = EmailAddress.from(email)
        if (accounts.findByEmail(address) != null) {
            throw DomainRejection("Un compte utilise déjà ce courriel.")
        }
        return factory.create(address, hashPassword())
    }

    fun save(account: Account) = accounts.save(account)

    fun announceRegistration(account: Account, now: Instant) {
        events.emit(AccountRegistered(account.id, now))
    }
}
