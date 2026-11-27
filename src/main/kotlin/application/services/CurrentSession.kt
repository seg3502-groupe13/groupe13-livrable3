package application.services

import domain.identity.SessionAccount

fun interface CurrentSession {
    fun account(): SessionAccount?
}

interface SessionLifecycle {
    fun start(account: SessionAccount)
    fun end()
}
