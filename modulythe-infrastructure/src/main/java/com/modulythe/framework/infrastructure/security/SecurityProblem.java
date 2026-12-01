package com.modulythe.framework.infrastructure.security;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/**
 * The resource server rejections, as RFC 9457 problem details without any internal detail.
 */
public enum SecurityProblem {

    /**
     * No valid bearer token: 401, with the {@code WWW-Authenticate: Bearer} challenge.
     */
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "A valid bearer token is required"),

    /**
     * Authenticated, but not allowed: 403.
     */
    FORBIDDEN(HttpStatus.FORBIDDEN, "Access is denied");

    private final HttpStatus status;
    private final String body;

    SecurityProblem(HttpStatus status, String detail) {
        this.status = status;
        this.body = """
                {"type":"about:blank","title":"%s","status":%d,"detail":"%s"}"""
                .formatted(status.getReasonPhrase(), status.value(), detail);
    }

    public HttpStatus status() {
        return status;
    }

    /**
     * Returns the problem content type and, for {@link #UNAUTHORIZED}, the bearer challenge.
     */
    public HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (this == UNAUTHORIZED) {
            headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        return headers;
    }

    /**
     * Returns the JSON body.
     */
    public String body() {
        return body;
    }
}
