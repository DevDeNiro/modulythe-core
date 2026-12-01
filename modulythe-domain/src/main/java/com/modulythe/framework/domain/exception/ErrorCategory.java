package com.modulythe.framework.domain.exception;

/**
 * Nature of a {@link BusinessException}, used by the infrastructure to choose the response status.
 */
public enum ErrorCategory {
    /**
     * A business rule is violated (default).
     */
    BUSINESS_RULE,
    /**
     * A value or an invariant is invalid.
     */
    VALIDATION,
    /**
     * The requested resource does not exist.
     */
    NOT_FOUND,
    /**
     * The operation conflicts with the current state, e.g. a duplicate.
     */
    CONFLICT,
    /**
     * The operation is not allowed for the current user.
     */
    FORBIDDEN
}
