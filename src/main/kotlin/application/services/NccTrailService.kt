package application.services

import domain.trails.Trail

/** Returns null when the available NCC catalogue does not contain the requested trail. */
fun interface NccTrailService {
    fun find(trailId: String): Trail?
    fun list(): List<Trail> = emptyList()
}

/** Signals a temporary loss of the catalogue rather than an authoritative missing trail. */
class NccUnavailable : RuntimeException()
