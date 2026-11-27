package application.services

import domain.identity.PasswordCredential

/** Produces a salted password verifier using a password hashing algorithm. */
fun interface PasswordHasher {
    fun hash(password: String): PasswordCredential
}

fun interface PasswordVerifier {
    fun matches(password: String, credential: PasswordCredential?): Boolean
}
