package com.modulythe.framework.domain.exception;

import java.io.Serial;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Signals that a business rule, an invariant or a precondition of the domain is violated.
 * <p>
 * It carries one or more {@link BusinessError}s and an {@link ErrorCategory} that the infrastructure translates into a
 * response status. Create it with {@link #of(String, String)} or {@link #of(ErrorCategory, String, String)}.
 */
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ErrorCategory category;

    @SuppressWarnings("serial") // List.copyOf returns a serializable list
    private final List<BusinessError> businessErrors;

    /**
     * @throws IllegalArgumentException if {@code businessErrors} is empty
     */
    public BusinessException(ErrorCategory category, List<BusinessError> businessErrors) {
        super(messageOf(businessErrors));
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.businessErrors = List.copyOf(businessErrors);
    }

    /**
     * Creates a {@link ErrorCategory#BUSINESS_RULE} exception with a single error.
     */
    public static BusinessException of(String code, String message) {
        return of(ErrorCategory.BUSINESS_RULE, code, message);
    }

    /**
     * Creates an exception of the given category with a single error.
     */
    public static BusinessException of(ErrorCategory category, String code, String message) {
        return new BusinessException(category, List.of(new BusinessError(code, message)));
    }

    public ErrorCategory getCategory() {
        return category;
    }

    public List<BusinessError> getBusinessErrors() {
        return businessErrors;
    }

    private static String messageOf(List<BusinessError> businessErrors) {
        if (Objects.isNull(businessErrors) || businessErrors.isEmpty()) {
            throw new IllegalArgumentException("businessErrors must not be empty");
        }
        return businessErrors.stream().map(BusinessError::message).collect(Collectors.joining(", "));
    }
}
