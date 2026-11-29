package infrastructure.persistence

import domain.hikers.Address
import domain.hikers.EmergencyContact
import domain.hikers.Hiker
import domain.hikers.HikerRepository
import domain.hikers.InvitationCodes
import domain.hikers.LiabilityWaiver
import domain.hikers.MembershipStatus
import domain.hikers.OrganizerCertification
import domain.hikers.PersonalProfile
import domain.hikers.SkillLevel
import domain.hikes.HikeDifficulty
import domain.identity.Account
import domain.identity.AccountRepository
import domain.identity.EmailAddress
import domain.identity.PasswordCredential
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Component
import java.sql.ResultSet
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

internal fun ResultSet.instant(column: String): Instant = getObject(column, OffsetDateTime::class.java).toInstant()
internal fun Instant.jdbcTime(): OffsetDateTime = atOffset(ZoneOffset.UTC)

@Component
class JdbcAccountRepository(private val jdbc: JdbcTemplate) : AccountRepository {
    override fun findByEmail(email: EmailAddress): Account? =
        jdbc.query("SELECT id, credential, administrator FROM accounts WHERE email = ?", { row, _ ->
            Account(row.getString("id"), email, PasswordCredential(row.getString("credential")),
                row.getBoolean("administrator"))
        }, email.value).singleOrNull()

    override fun save(account: Account) {
        jdbc.update("MERGE INTO accounts (id, email, credential, administrator) KEY(id) VALUES (?, ?, ?, ?)",
            account.id, account.email.value, account.credential.encoded, account.isAdministrator)
    }
}

@Component
class JdbcHikerRepository(private val jdbc: JdbcTemplate) : HikerRepository {
    private val mapper = RowMapper { row, _ ->
        val address = Address(row.getString("street"), row.getString("city"), row.getString("province"),
            row.getString("postal_code"), row.getString("country"))
        val emergencyContact = EmergencyContact(row.getString("emergency_name"), row.getString("emergency_phone"))
        val profile = PersonalProfile(row.getString("first_name"), row.getString("last_name"),
            row.getString("phone"), address, emergencyContact, SkillLevel.valueOf(row.getString("skill")))
        val waiver = LiabilityWaiver(row.instant("waiver_at"), row.getString("guardian"))
        val certification = row.getString("certificate_number")?.let { number ->
            OrganizerCertification(number, row.getObject("issued_on", LocalDate::class.java),
                row.getObject("expires_on", LocalDate::class.java),
                HikeDifficulty.valueOf(row.getString("maximum_difficulty")))
        }
        Hiker(row.getString("id"), row.getString("email"), row.getObject("birth_date", LocalDate::class.java),
            profile, waiver, MembershipStatus.valueOf(row.getString("membership")), certification)
    }

    override fun find(id: String): Hiker? =
        jdbc.query("SELECT * FROM hikers WHERE id = ?", mapper, id).singleOrNull()

    override fun all(): List<Hiker> = jdbc.query("SELECT * FROM hikers ORDER BY last_name, first_name, id", mapper)

    override fun save(hiker: Hiker) {
        val (firstName, lastName, phone, address, contact, skill) = hiker.profile
        val certification = hiker.organizerCertification
        jdbc.update(
            """
            MERGE INTO hikers (id, email, birth_date, first_name, last_name, phone, street, city, province,
                postal_code, country, emergency_name, emergency_phone, skill, waiver_at, guardian, membership,
                certificate_number, issued_on, expires_on, maximum_difficulty)
            KEY(id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            hiker.id, hiker.email, hiker.dateOfBirth, firstName, lastName, phone, address.street, address.city,
            address.province, address.postalCode, address.country, contact.name, contact.phone, skill.name,
            hiker.waiver.acceptedAt.jdbcTime(), hiker.waiver.legalGuardianName, hiker.membershipStatus.name,
            certification?.certificateNumber, certification?.issuedOn, certification?.expiresOn,
            certification?.maximumDifficulty?.name,
        )
    }
}

@Component
class JdbcInvitationCodes(private val jdbc: JdbcTemplate) : InvitationCodes {
    override fun isValid(code: String): Boolean =
        jdbc.queryForObject("SELECT COUNT(*) FROM invitation_codes WHERE code = ?", Int::class.java, code) == 1
}
