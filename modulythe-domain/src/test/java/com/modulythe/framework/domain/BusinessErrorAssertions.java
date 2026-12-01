package com.modulythe.framework.domain;

import com.modulythe.framework.domain.exception.BusinessError;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public final class BusinessErrorAssertions {

    private BusinessErrorAssertions() {
    }

    public static void assertBusinessError(ThrowingCallable call, ErrorCategory category, String code) {
        assertThatThrownBy(call).isInstanceOfSatisfying(BusinessException.class, exception -> {
            assertThat(exception.getCategory()).isEqualTo(category);
            assertThat(exception.getBusinessErrors()).extracting(BusinessError::code).containsExactly(code);
        });
    }
}
