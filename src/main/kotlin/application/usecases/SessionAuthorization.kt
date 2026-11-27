package application.usecases

import application.services.CurrentSession
import domain.identity.SessionAccount

class AuthorizationDenied(message: String) : RuntimeException(message)

internal fun CurrentSession.requireAccount(): SessionAccount =
    account() ?: throw AuthorizationDenied("Une session authentifiée est requise.")

internal fun CurrentSession.requireAdministrator(): SessionAccount =
    requireAccount().also {
        if (!it.isAdministrator) throw AuthorizationDenied("Cette action est réservée à un administrateur.")
    }
