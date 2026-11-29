package infrastructure.config

import application.services.CurrentSession
import application.services.EmailService
import application.services.NccTrailService
import application.services.PasswordHasher
import application.services.PasswordVerifier
import application.services.SessionLifecycle
import application.services.WeatherService
import application.usecases.CancelHike
import application.usecases.CancelSignUp
import application.usecases.CreateHike
import application.usecases.HikeRegistrationsView
import application.usecases.HikerViews
import application.usecases.RegisterHiker
import application.usecases.SessionCommands
import application.usecases.SignUpForHike
import application.usecases.TrailQueries
import application.usecases.UpdateHiker
import application.usecases.implementation.BrowseHikesImplementation
import application.usecases.implementation.CancelHikeImplementation
import application.usecases.implementation.CancelSignUpImplementation
import application.usecases.implementation.CloseHikeImplementation
import application.usecases.implementation.CreateHikeImplementation
import application.usecases.implementation.HikeMaintenance
import application.usecases.implementation.RegisterHikerImplementation
import application.usecases.implementation.SendHikeReminderImplementation
import application.usecases.implementation.SignUpForHikeImplementation
import application.usecases.implementation.UpdateHikerImplementation
import domain.hikers.HikerFactory
import domain.hikers.HikerRepository
import domain.hikers.HikersFacade
import domain.hikers.InvitationCodes
import domain.hikes.HikeFactory
import domain.hikes.HikeRepository
import domain.hikes.HikesFacade
import domain.identity.AccountFactory
import domain.identity.AccountRepository
import domain.identity.IdentityFacade
import domain.notifications.NotificationFactory
import domain.notifications.NotificationRepository
import domain.notifications.NotificationsFacade
import domain.registrations.RegistrationFactory
import domain.registrations.RegistrationRepository
import domain.registrations.RegistrationsFacade
import domain.reporting.ReportingFacade
import domain.reporting.TrailUsageSource
import domain.shared.DomainEventEmitter
import domain.trails.TrailRepository
import domain.trails.TrailsFacade
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration(proxyBeanMethods = false)
class UseCasesConfiguration {
    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun identity(accounts: AccountRepository, factory: AccountFactory, events: DomainEventEmitter) =
        IdentityFacade(accounts, factory, events)

    @Bean
    fun hikers(
        repository: HikerRepository, factory: HikerFactory, invitations: InvitationCodes, events: DomainEventEmitter,
    ) = HikersFacade(repository, factory, invitations, events)

    @Bean
    fun hikes(repository: HikeRepository, factory: HikeFactory, events: DomainEventEmitter) =
        HikesFacade(repository, factory, events)

    @Bean
    fun registrations(repository: RegistrationRepository, factory: RegistrationFactory, events: DomainEventEmitter) =
        RegistrationsFacade(repository, factory, events)

    @Bean
    fun notifications(
        repository: NotificationRepository, factory: NotificationFactory, delivery: EmailService,
        events: DomainEventEmitter,
    ) = NotificationsFacade(repository, factory, delivery, events, sendNoticesImmediately = false)

    @Bean
    fun trails(repository: TrailRepository) = TrailsFacade(repository)

    @Bean
    fun reporting(source: TrailUsageSource) = ReportingFacade(source)

    @Bean
    fun sessionCommands(
        identity: IdentityFacade, hikers: HikersFacade, verifier: PasswordVerifier, session: CurrentSession,
        lifecycle: SessionLifecycle, clock: Clock,
    ) = SessionCommands(identity, hikers, verifier, session, lifecycle, clock)

    @Bean
    fun hikerViews(session: CurrentSession, hikers: HikersFacade) = HikerViews(session, hikers)

    @Bean
    fun hikeRegistrationsView(
        session: CurrentSession, hikes: HikesFacade, registrations: RegistrationsFacade, clock: Clock,
    ) = HikeRegistrationsView(session, hikes, registrations, clock)

    @Bean
    fun trailQueries(
        session: CurrentSession, trails: TrailsFacade, ncc: NccTrailService, reporting: ReportingFacade,
    ) = TrailQueries(session, trails, ncc, reporting)

    @Bean
    fun browseHikes(
        session: CurrentSession, hikes: HikesFacade, hikers: HikersFacade, registrations: RegistrationsFacade, clock: Clock,
    ) = BrowseHikesImplementation(session, hikes, hikers, registrations, clock)

    @Bean
    fun registerHiker(identity: IdentityFacade, hikers: HikersFacade, passwords: PasswordHasher, clock: Clock): RegisterHiker =
        RegisterHikerImplementation(identity, hikers, passwords, clock)

    @Bean
    fun updateHiker(session: CurrentSession, hikers: HikersFacade, clock: Clock): UpdateHiker =
        UpdateHikerImplementation(session, hikers, clock)

    @Bean
    fun createHike(
        session: CurrentSession, hikers: HikersFacade, trails: TrailsFacade, ncc: NccTrailService,
        hikes: HikesFacade, clock: Clock,
    ): CreateHike = CreateHikeImplementation(session, hikers, trails, ncc, hikes, clock)

    @Bean
    fun cancelHike(
        session: CurrentSession, hikes: HikesFacade, registrations: RegistrationsFacade,
        hikers: HikersFacade, notifications: NotificationsFacade, clock: Clock,
    ): CancelHike = CancelHikeImplementation(session, hikes, registrations, hikers, notifications, clock)

    @Bean
    fun signUpForHike(
        hikers: HikersFacade, hikes: HikesFacade, registrations: RegistrationsFacade,
        notifications: NotificationsFacade, session: CurrentSession, clock: Clock,
    ): SignUpForHike = SignUpForHikeImplementation(hikers, hikes, registrations, notifications, session, clock)

    @Bean
    fun cancelSignUp(
        hikers: HikersFacade, hikes: HikesFacade, registrations: RegistrationsFacade,
        notifications: NotificationsFacade, session: CurrentSession, clock: Clock,
    ): CancelSignUp = CancelSignUpImplementation(hikers, hikes, registrations, notifications, session, clock)

    @Bean
    fun closeHike(hikes: HikesFacade, clock: Clock) = CloseHikeImplementation(hikes, clock)

    @Bean
    fun sendHikeReminder(
        hikes: HikesFacade, registrations: RegistrationsFacade, hikers: HikersFacade,
        weather: WeatherService, notifications: NotificationsFacade, clock: Clock,
    ) = SendHikeReminderImplementation(hikes, registrations, hikers, weather, notifications, clock)

    @Bean
    fun hikeMaintenance(
        hikes: HikesFacade, close: CloseHikeImplementation, reminder: SendHikeReminderImplementation,
        notifications: NotificationsFacade, email: EmailService, clock: Clock,
    ) = HikeMaintenance(hikes, close, reminder, notifications, email, clock)
}
