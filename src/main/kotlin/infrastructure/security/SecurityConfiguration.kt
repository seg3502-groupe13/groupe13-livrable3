package infrastructure.security

import jakarta.servlet.DispatcherType
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
class SecurityConfiguration {
    @Bean
    fun contexts() = HttpSessionSecurityContextRepository().apply { setDisableUrlRewriting(true) }

    @Bean
    fun csrfTokens(): CookieCsrfTokenRepository =
        CookieCsrfTokenRepository.withHttpOnlyFalse().apply {
            setCookieCustomizer { it.sameSite("Strict").path("/") }
        }

    @Bean
    fun apiSecurity(
        http: HttpSecurity, contexts: HttpSessionSecurityContextRepository, csrfTokens: CookieCsrfTokenRepository,
    ): SecurityFilterChain = http
        .csrf {
            // Angular sends the cookie value in a custom header. No token is rendered in a response body.
            it.csrfTokenRepository(csrfTokens)
                .csrfTokenRequestHandler(CsrfTokenRequestAttributeHandler())
        }
        .securityContext { it.securityContextRepository(contexts) }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED) }
        .authorizeHttpRequests {
            it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/hikes", "/api/session").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/hikers/register", "/api/session").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/hikers").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/hikers/*/membership", "/api/hikers/*/certification").hasRole("ADMIN")
                .requestMatchers("/api/reports/**", "/api/scheduler/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll()
        }
        .requestCache { it.disable() }
        .httpBasic { it.disable() }
        .formLogin { it.disable() }
        .logout { it.disable() }
        .exceptionHandling {
            it.authenticationEntryPoint { _, response, _ ->
                response.writeProblem(401, "Une session authentifiée est requise.")
            }
            it.accessDeniedHandler { _, response, _ ->
                response.writeProblem(403, "Vous n’êtes pas autorisé à effectuer cette action. Rechargez la page si nécessaire.")
            }
        }
        .build()

    private fun HttpServletResponse.writeProblem(code: Int, message: String) {
        status = code
        contentType = MediaType.APPLICATION_JSON_VALUE
        characterEncoding = "UTF-8"
        writer.write("""{"message":"$message"}""")
    }
}
