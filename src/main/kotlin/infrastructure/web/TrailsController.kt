package infrastructure.web

import application.usecases.TrailQueries
import application.usecases.TrailView
import domain.reporting.TrailUsageReport
import infrastructure.config.CommandRunner
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
class TrailsController(private val trails: TrailQueries, private val commands: CommandRunner) {
    @GetMapping("/api/trails")
    fun catalogue(): List<TrailView> = commands.read(trails::list)

    @GetMapping("/api/reports/trail-usage")
    fun usage(
        @RequestParam trailId: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) start: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) end: LocalDate,
    ): TrailUsageReport = commands.read { trails.usage(trailId, start, end) }
}
