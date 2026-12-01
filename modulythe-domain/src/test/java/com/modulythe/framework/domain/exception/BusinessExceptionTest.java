package com.modulythe.framework.domain.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

class BusinessExceptionTest {

    @Test
    void ofCreatesABusinessRuleErrorByDefault() {
        BusinessException exception = BusinessException.of("ORDER_SHIPPED", "Order already shipped");

        assertThat(exception.getCategory()).isEqualTo(ErrorCategory.BUSINESS_RULE);
        assertThat(exception.getBusinessErrors())
                .containsExactly(new BusinessError("ORDER_SHIPPED", "Order already shipped"));
        assertThat(exception).hasMessage("Order already shipped");
    }

    @Test
    void ofAcceptsACategory() {
        BusinessException exception = BusinessException.of(ErrorCategory.NOT_FOUND, "ORDER_NOT_FOUND", "Unknown order");

        assertThat(exception.getCategory()).isEqualTo(ErrorCategory.NOT_FOUND);
    }

    @Test
    void joinsTheMessagesOfSeveralErrorsAndCopiesThem() {
        List<BusinessError> errors = new ArrayList<>(List.of(
                new BusinessError("NAME_REQUIRED", "Name is required"),
                new BusinessError("EMAIL_INVALID", "Email is invalid")));

        BusinessException exception = new BusinessException(ErrorCategory.VALIDATION, errors);
        errors.clear();

        assertThat(exception).hasMessage("Name is required, Email is invalid");
        assertThat(exception.getBusinessErrors()).hasSize(2);
    }

    @Test
    void requiresAtLeastOneError() {
        assertThatIllegalArgumentException().isThrownBy(() -> new BusinessException(ErrorCategory.BUSINESS_RULE, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new BusinessException(ErrorCategory.BUSINESS_RULE, null));
    }

    @Test
    void requiresACategory() {
        List<BusinessError> errors = List.of(new BusinessError("CODE", "message"));

        assertThatNullPointerException().isThrownBy(() -> new BusinessException(null, errors));
    }

    @Test
    void errorHasNoDetailsByDefault() {
        assertThat(new BusinessError("CODE", "message").additionalInfo()).isEmpty();
    }

    @Test
    void errorDetailsAreAnImmutableCopy() {
        Map<String, String> details = new HashMap<>(Map.of("field", "name"));

        BusinessError error = new BusinessError("NAME_REQUIRED", "Name is required", details);
        details.put("other", "value");

        assertThat(error.additionalInfo()).containsExactly(entry("field", "name"));
        assertThatThrownBy(() -> error.additionalInfo().put("key", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void errorRequiresACodeAndAMessage(String blank) {
        assertThatIllegalArgumentException().isThrownBy(() -> new BusinessError(blank, "message"));
        assertThatIllegalArgumentException().isThrownBy(() -> new BusinessError("CODE", blank));
    }
}
