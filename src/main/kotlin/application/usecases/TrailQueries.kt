package application.usecases

import application.services.CurrentSession
import application.services.NccTrailService
import application.services.NccUnavailable
import domain.hikes.HikeDifficulty
import domain.reporting.ReportPeriod
import domain.reporting.ReportingFacade
import domain.reporting.TrailUsageReport
import domain.shared.DomainRejection
import domain.trails.TrailsFacade
import java.time.LocalDate

data class TrailView(val id: String, val name: String, val difficulty: HikeDifficulty, val meetingPoint: String)

class TrailQueries(
    private val session: CurrentSession,
    private val trails: TrailsFacade,
    private val ncc: NccTrailService,
    private val reporting: ReportingFacade,
) {
    fun list(): List<TrailView> {
        session.requireAccount()
        val catalogue = try {
            ncc.list()
        } catch (_: NccUnavailable) {
            trails.catalogue()
        }
        return catalogue.filter { it.inNationalCapitalRegion && it.hikingPermitted }
            .sortedBy { it.name }
            .map { TrailView(it.id, it.name, it.difficulty, it.meetingPoint) }
    }

    fun usage(trailId: String, start: LocalDate, end: LocalDate): TrailUsageReport {
        session.requireAdministrator()
        if (trailId.isBlank()) throw DomainRejection("Un sentier doit être sélectionné.")
        return reporting.trailUsage(trailId, ReportPeriod(start, end))
    }
}
