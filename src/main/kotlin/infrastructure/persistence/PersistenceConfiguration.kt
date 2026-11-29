package infrastructure.persistence

import application.services.PasswordHasher
import com.fasterxml.jackson.databind.ObjectMapper
import domain.hikers.Address
import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerFactory
import domain.hikers.HikerRepository
import domain.hikers.LiabilityWaiver
import domain.hikers.OrganizerCertification
import domain.hikers.PersonalProfile
import domain.hikers.SkillLevel
import domain.hikes.CLUB_ZONE
import domain.hikes.Hike
import domain.hikes.HikeDifficulty
import domain.hikes.HikeFactory
import domain.identity.Account
import domain.identity.AccountFactory
import domain.identity.AccountRepository
import domain.identity.EmailAddress
import domain.notifications.Notification
import domain.notifications.NotificationFactory
import domain.registrations.Registration
import domain.registrations.RegistrationFactory
import domain.shared.DomainEventEmitter
import org.springframework.boot.ApplicationRunner
import org.springframework.context.ApplicationEventPublisher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

@Configuration(proxyBeanMethods = false)
class PersistenceConfiguration {
    @Bean
    fun accountFactory() = AccountFactory { email, credential -> Account(newId(), email, credential) }

    @Bean
    fun hikerFactory() = HikerFactory { id, email, birthDate, profile, waiver -> Hiker(id, email, birthDate, profile, waiver) }

    @Bean
    fun hikeFactory() = HikeFactory { organizer, plan, trail, now -> Hike(newId(), organizer, plan, trail, now) }

    @Bean
    fun registrationFactory() = RegistrationFactory { hike, hiker, status, now ->
        Registration(newId(), hike, hiker, status, now)
    }

    @Bean
    fun notificationFactory() = NotificationFactory { key, content -> Notification(newId(), key, content) }

    @Bean
    fun domainEvents(publisher: ApplicationEventPublisher) = DomainEventEmitter { event ->
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(object : TransactionSynchronization {
                override fun afterCommit() = publisher.publishEvent(event)
            })
        } else {
            publisher.publishEvent(event)
        }
    }

    @Bean
    fun importInitialData(
        trails: JdbcTrailRepository,
        json: ObjectMapper,
        transactionManager: PlatformTransactionManager,
        environment: Environment,
        jdbc: JdbcTemplate,
        accounts: AccountRepository,
        hikers: HikerRepository,
        hasher: PasswordHasher,
        clock: Clock,
    ) = ApplicationRunner {
        TransactionTemplate(transactionManager).executeWithoutResult {
            trails.importIfEmpty(json)
            val demo = environment.getProperty("car.demo.enabled", Boolean::class.java, false)
            val codes = environment.getProperty("car.invitation-codes").orEmpty().split(',')
                .map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            if (demo) {
                codes += listOf("CAIRN-2026", "SENTIER-2026")
                seedDemoAccounts(accounts, hikers, hasher, clock)
            }
            codes.forEach { jdbc.update("MERGE INTO invitation_codes (code) KEY(code) VALUES (?)", it) }
        }
    }

    private fun seedDemoAccounts(
        accounts: AccountRepository,
        hikers: HikerRepository,
        hasher: PasswordHasher,
        clock: Clock,
    ) {
        val today = LocalDate.now(clock.withZone(CLUB_ZONE))
        val organizer = OrganizerCertification("CAIRN-DEMO", today.minusDays(1), today.plusYears(5),
            HikeDifficulty.VERY_HARD)
        for ((role, name) in listOf("admin" to "Camille", "organisateur" to "Claude", "randonneur" to "Dominique")) {
            val email = EmailAddress.from("$role@cairn.example")
            if (accounts.findByEmail(email) != null) continue
            val account = Account(newId(), email, hasher.hash("Cairn-Local-2026!"), role == "admin")
            accounts.save(account)
            val profile = PersonalProfile(name, "Cairn", "613-555-0100",
                Address("1 rue Cairn", "Gatineau", "Québec", "J8X 1A1", "Canada"),
                EmergencyContact("Contact de démo", "613-555-0101"), SkillLevel.INTERMEDIATE)
            hikers.save(Hiker(account.id, email.value, today.minusYears(30), profile,
                LiabilityWaiver(clock.instant(), null), organizerCertification = organizer.takeIf { role == "organisateur" }))
        }
    }

    private fun newId() = UUID.randomUUID().toString()
}
