package infrastructure.services

import application.services.EmailService
import application.services.WeatherService
import com.fasterxml.jackson.databind.ObjectMapper
import domain.hikes.CLUB_ZONE
import domain.notifications.Notification
import domain.notifications.Precipitation
import jakarta.mail.MessagingException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Component
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant

@Component
class OpenMeteoWeatherService(
    private val json: ObjectMapper,
    @Value("\${car.weather.url}") private val endpoint: String,
) : WeatherService {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(1500)).build()
    private val coordinates = Regex("""\((-?\d+(?:\.\d+)?), (-?\d+(?:\.\d+)?)\)$""")

    override fun forecast(meetingPoint: String, startAt: Instant): Precipitation? {
        val position = coordinates.find(meetingPoint)?.groupValues ?: return null
        val day = startAt.atZone(CLUB_ZONE).toLocalDate()
        return try {
            val query = "latitude=${position[1]}&longitude=${position[2]}&daily=rain_sum,showers_sum,snowfall_sum" +
                "&start_date=$day&end_date=$day&timezone=America%2FToronto"
            val request = HttpRequest.newBuilder(URI.create("$endpoint?$query")).timeout(Duration.ofSeconds(3)).build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() != 200) return null
            val daily = json.readTree(response.body()).path("daily")
            if (daily.path("time").path(0).asText() != day.toString()) return null
            val rain = daily.path("rain_sum").path(0)
            val showers = daily.path("showers_sum").path(0)
            val snow = daily.path("snowfall_sum").path(0)
            if (listOf(rain, showers, snow).any { !it.isNumber }) return null
            when {
                snow.asDouble() > 0 -> Precipitation.SNOW
                rain.asDouble() > 0 || showers.asDouble() > 0 -> Precipitation.RAIN
                else -> Precipitation.NONE
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        }
    }
}

@Component
class SmtpEmailService(
    private val mail: JavaMailSender,
    @Value("\${car.mail.from}") private val from: String,
) : EmailService {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(notification: Notification): Boolean = try {
        val message = mail.createMimeMessage()
        val helper = MimeMessageHelper(message, Charsets.UTF_8.name())
        helper.setFrom(from)
        helper.setTo(notification.content.recipientEmail)
        helper.setSubject(notification.content.subject)
        helper.setText(notification.content.body)
        message.setHeader("Message-ID", "<${notification.id}@car-hms.local>")
        mail.send(message)
        true
    } catch (_: MailException) {
        log.warn("Le service SMTP n'a pas accepté la notification {}.", notification.id)
        false
    } catch (_: MessagingException) {
        log.warn("Impossible de préparer la notification {}.", notification.id)
        false
    }
}
