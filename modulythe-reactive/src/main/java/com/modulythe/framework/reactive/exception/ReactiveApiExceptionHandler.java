package com.modulythe.framework.reactive.exception;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import com.modulythe.framework.infrastructure.exception.ProblemDetails;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.result.method.annotation.ResponseEntityExceptionHandler;

/**
 * Renders the errors of {@link RestController}s as RFC 9457 problem details.
 * <p>
 * WebFlux errors keep their status (400, 404, 405...) and a {@link BusinessException} gets the status of its
 * {@link ErrorCategory}. Any other exception, security ones included, is left to Spring Boot and Spring Security.
 * View controllers are not affected: applications keep rendering their HTML errors themselves.
 */
@RestControllerAdvice(annotations = RestController.class)
public class ReactiveApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusinessException(BusinessException exception) {
        ProblemDetail problem = ProblemDetails.of(exception);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }
}
