package com.modulythe.framework.domain.exception;

import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;
import java.util.Map;

/**
 * A business error: a stable code for machines, a message for humans and optional details.
 *
 * @param code           stable error code, e.g. {@code ORDER_ALREADY_SHIPPED}
 * @param message        human-readable message
 * @param additionalInfo extra details, e.g. the invalid field
 */
public record BusinessError(String code, String message, Map<String, String> additionalInfo) implements Serializable {

    public BusinessError {
        if (StringUtils.isBlank(code)) {
            throw new IllegalArgumentException("code must not be blank");
        }
        if (StringUtils.isBlank(message)) {
            throw new IllegalArgumentException("message must not be blank");
        }
        additionalInfo = Map.copyOf(additionalInfo);
    }

    public BusinessError(String code, String message) {
        this(code, message, Map.of());
    }
}
