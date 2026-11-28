package application.usecases.implementation

import application.dtos.queries.CloseHikeQuery
import application.usecases.CloseHike
import domain.hikes.HikesFacade
import java.time.Clock
import java.time.Instant

class CloseHikeImplementation(private val hikes: HikesFacade, private val clock: Clock) : CloseHike {
    override fun closeHike(query: CloseHikeQuery) {
        closeAt(query.hikeId, clock.instant())
    }

    internal fun closeAt(hikeId: String, now: Instant) {
        hikes.close(hikeId, now)
    }
}
