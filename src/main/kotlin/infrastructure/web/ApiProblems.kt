package infrastructure.web

import application.usecases.AuthorizationDenied
import application.usecases.InvalidCredentials
import domain.shared.DomainRejection
import org.springframework.http.HttpStatus
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException

data class ApiProblem(val message: String)

@RestControllerAdvice
class ApiProblems {
    @ExceptionHandler(InvalidCredentials::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun invalidCredentials(failure: InvalidCredentials) = ApiProblem(failure.message.orEmpty())

    @ExceptionHandler(AuthorizationDenied::class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    fun denied(failure: AuthorizationDenied) = ApiProblem(failure.message.orEmpty())

    @ExceptionHandler(DomainRejection::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun rejected(failure: DomainRejection) = ApiProblem(failure.message.orEmpty())

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
        MissingServletRequestParameterException::class,
    )
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun invalidRequest() = ApiProblem("Des champs de la demande sont manquants ou invalides.")
}
