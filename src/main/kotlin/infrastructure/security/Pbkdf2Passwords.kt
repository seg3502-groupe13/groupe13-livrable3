package infrastructure.security

import application.services.PasswordHasher
import application.services.PasswordVerifier
import domain.identity.PasswordCredential
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class Pbkdf2Passwords : PasswordHasher, PasswordVerifier {
    private val encoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()
    private val missingAccountHash = encoder.encode(UUID.randomUUID().toString())

    override fun hash(password: String): PasswordCredential = PasswordCredential(encoder.encode(password))

    override fun matches(password: String, credential: PasswordCredential?): Boolean =
        encoder.matches(password, credential?.encoded ?: missingAccountHash)
}
