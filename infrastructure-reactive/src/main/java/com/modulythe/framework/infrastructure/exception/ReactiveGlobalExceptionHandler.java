package com.modulythe.framework.infrastructure.exception;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Global exception handler for Reactive (WebFlux) applications.
 * <p>
 * In production mode, sensitive error details are hidden from clients and logged server-side.
 * A unique error reference ID (TraceId when available, otherwise UUID) is provided to clients for support purposes.
 * </p>
 */
@RestControllerAdvice
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class ReactiveGlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReactiveGlobalExceptionHandler.class);
    private static final String GENERIC_ERROR_MESSAGE = "An unexpected error occurred. Please contact support with reference ID: ";

    private final Tracer tracer;

    @Value("${modulythe.exception.expose-details:false}")
    private boolean exposeDetails;

    public ReactiveGlobalExceptionHandler(@Autowired(required = false) @Nullable Tracer tracer) {
        this.tracer = tracer;
        if (tracer == null) {
            LOGGER.info("Micrometer Tracer not available - using UUID for error reference IDs");
        } else {
            LOGGER.info("Micrometer Tracer available - using TraceId for error reference IDs");
        }
    }

    @ExceptionHandler(TechnicalException.class)
    public ResponseEntity<ErrorResponse> handleTechnicalException(@NonNull TechnicalException ex, @NonNull ServerWebExchange exchange) {
        String errorId = generateErrorId();
        String path = exchange.getRequest().getPath().value();
        LOGGER.error("[{}] TechnicalException at {}: {}", errorId, path, ex.getMessage(), ex);

        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Technical Error",
                getSafeMessage(ex.getMessage(), errorId),
                path
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MalFormedQueryException.class)
    public ResponseEntity<ErrorResponse> handleMalFormedQueryException(@NonNull MalFormedQueryException ex, @NonNull ServerWebExchange exchange) {
        String errorId = generateErrorId();
        String path = exchange.getRequest().getPath().value();
        LOGGER.warn("[{}] MalFormedQueryException at {}: {}", errorId, path, ex.getMessage());

        // MalFormedQueryException messages are generally safe to expose as they describe query syntax issues
        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "MalFormed Query",
                ex.getMessage(),
                path
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(@NonNull IllegalArgumentException ex, @NonNull ServerWebExchange exchange) {
        String errorId = generateErrorId();
        String path = exchange.getRequest().getPath().value();
        LOGGER.warn("[{}] IllegalArgumentException at {}: {}", errorId, path, ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Invalid Argument",
                getSafeMessage(ex.getMessage(), errorId),
                path
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ErrorResponse> handleSecurityException(@NonNull SecurityException ex, @NonNull ServerWebExchange exchange) {
        String errorId = generateErrorId();
        String path = exchange.getRequest().getPath().value();
        LOGGER.error("[{}] SecurityException at {}: {}", errorId, path, ex.getMessage(), ex);

        // Never expose security exception details
        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.FORBIDDEN.value(),
                "Access Denied",
                "Access denied. Reference ID: " + errorId,
                path
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    /**
     * A {@link ResponseStatusException} (and its subclasses, e.g. {@code NoResourceFoundException} for a missing
     * static resource, {@code MethodNotAllowedException}, or a 403 raised by an application guard) already carries
     * the HTTP status chosen by the framework or the application: it must not be turned into a 500 by
     * {@link #handleGenericException}.
     * <p>
     * The original exception is propagated unchanged, so that the {@code WebExceptionHandler} chain (Spring Boot's
     * default error handling or the application's own error handler) renders the response with its original
     * status. Client errors (4xx) are logged at WARN without stack trace.
     * </p>
     */
    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleResponseStatusException(@NonNull ResponseStatusException ex, @NonNull ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        if (ex.getStatusCode().is5xxServerError()) {
            LOGGER.error("ResponseStatusException {} at {}: {}", ex.getStatusCode(), path, ex.getReason(), ex);
        } else {
            LOGGER.warn("{} at {}: {}", ex.getStatusCode(), path, ex.getReason());
        }
        // Re-signalling the original exception lets it reach the WebExceptionHandler chain untouched.
        return Mono.error(ex);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(@NonNull Exception ex, @NonNull ServerWebExchange exchange) {
        String errorId = generateErrorId();
        String path = exchange.getRequest().getPath().value();
        LOGGER.error("[{}] Unexpected exception at {}: {}", errorId, path, ex.getMessage(), ex);

        // Never expose raw exception messages for generic exceptions in production
        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Unexpected Error",
                exposeDetails ? ex.getMessage() : GENERIC_ERROR_MESSAGE + errorId,
                path
        );
        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Returns the exception message if details are exposed, otherwise a generic message with error ID.
     */
    private String getSafeMessage(String originalMessage, String errorId) {
        if (exposeDetails) {
            return originalMessage;
        }
        return GENERIC_ERROR_MESSAGE + errorId;
    }

    /**
     * Generates a unique error reference ID for tracking purposes.
     * Uses TraceId from Micrometer Tracing if available, otherwise falls back to UUID.
     */
    private String generateErrorId() {
        if (tracer != null) {
            Span currentSpan = tracer.currentSpan();
            if (currentSpan != null) {
                return currentSpan.context().traceId();
            }
        }
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
