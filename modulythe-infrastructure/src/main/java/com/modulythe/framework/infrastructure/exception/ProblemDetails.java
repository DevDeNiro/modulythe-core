package com.modulythe.framework.infrastructure.exception;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/**
 * Translates business errors into HTTP responses. Used by the servlet and reactive exception handlers, and reusable by
 * applications that render their errors themselves (HTML pages, HTMX fragments...).
 */
public final class ProblemDetails {

    private ProblemDetails() {
    }

    public static HttpStatus statusOf(ErrorCategory category) {
        return switch (category) {
            case BUSINESS_RULE -> HttpStatus.UNPROCESSABLE_CONTENT;
            case VALIDATION -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
        };
    }

    /**
     * Returns an RFC 9457 problem detail: the status of the error category, the exception message as detail, and the
     * business errors (code, message, details) in the {@code errors} property.
     */
    public static ProblemDetail of(BusinessException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(statusOf(exception.getCategory()), exception.getMessage());
        problem.setProperty("errors", exception.getBusinessErrors());
        return problem;
    }
}
