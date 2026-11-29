package infrastructure.persistence

import application.services.NccTrailService
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import domain.hikes.HikeDifficulty
import domain.trails.Trail
import domain.trails.TrailRepository
import domain.trails.TrailSeason
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Component
import java.time.MonthDay

@Component
class JdbcTrailRepository(private val jdbc: JdbcTemplate) : TrailRepository {
    private val allYear = TrailSeason(MonthDay.of(1, 1), MonthDay.of(12, 31))
    private val summer = TrailSeason(MonthDay.of(4, 15), MonthDay.of(11, 30))
    private val winter = TrailSeason(MonthDay.of(12, 1), MonthDay.of(4, 14))

    private val mapper = RowMapper { row, _ ->
        val name = row.getString("name")
        val id = row.getString("id")
        val position = "${row.getDouble("latitude")}, ${row.getDouble("longitude")}"
        val site = if (id == "ccn-667") "Centre des visiteurs du parc de la Gatineau" else "Départ CCN : $name"
        val seasons = when (row.getString("season").substringBefore(" /")) {
            "Year-Round" -> listOf(allYear)
            "Summer" -> listOf(summer)
            "Winter" -> listOf(winter)
            else -> emptyList()
        }
        val difficulty = when (row.getString("difficulty").substringBefore(" /")) {
            "Easy" -> HikeDifficulty.EASY
            "Moderate" -> HikeDifficulty.MODERATE
            "Difficult" -> HikeDifficulty.HARD
            "Most Difficult" -> HikeDifficulty.VERY_HARD
            else -> error("Cote CCN inconnue pour $id")
        }
        Trail(id, name, difficulty, "$site ($position)", true, true, seasons)
    }

    override fun find(trailId: String): Trail? =
        jdbc.query("SELECT * FROM trails WHERE id = ?", mapper, trailId).singleOrNull()

    override fun all(): List<Trail> =
        jdbc.query("SELECT * FROM trails ORDER BY LOWER(name), id", mapper).filter { it.seasons.isNotEmpty() }

    fun importIfEmpty(json: ObjectMapper) {
        if (jdbc.queryForObject("SELECT COUNT(*) FROM trails", Int::class.java) != 0) return
        val features: JsonNode = ClassPathResource("ccn-trails.json").inputStream.use { json.readTree(it) }
        jdbc.batchUpdate(
            """
            INSERT INTO trails (id, name, path_type, surface, parking, season, difficulty, sector, portfolio,
                winter_walking, latitude, longitude)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            features.map { feature ->
                arrayOf<Any?>(feature["id"].asText(), feature["name"].asText(), feature["type"].intValue(),
                    feature["surface"].asText(null), feature["parking"].asText(null), feature["season"].asText(),
                    feature["difficulty"].asText(), feature["sector"].asText(null), feature["portfolio"].asText(null),
                    feature["winterWalking"].asBoolean(), feature["latitude"].asDouble(), feature["longitude"].asDouble())
            },
        )
    }
}

/** The verified NCC replica is the catalogue served by this deployment. */
@Component
class ReplicatedNccTrailService(private val repository: TrailRepository) : NccTrailService {
    override fun find(trailId: String): Trail? = repository.find(trailId)
    override fun list(): List<Trail> = repository.all()
}
