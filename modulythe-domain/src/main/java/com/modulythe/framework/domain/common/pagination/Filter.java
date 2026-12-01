package com.modulythe.framework.domain.common.pagination;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * A filter of a query. On several properties, the filter matches when any of them matches (e.g. a text search on the
 * title or the description).
 *
 * @param properties the filtered properties
 * @param operator   the comparison
 * @param values     the typed operands, as many as the operator expects
 */
public record Filter(List<String> properties, FilterOperator operator, List<Object> values) {

    /**
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if a property is blank, the number of
     *                           values does not fit the operator, a CONTAINS value is not a text or BETWEEN bounds are
     *                           reversed
     */
    public Filter {
        Objects.requireNonNull(operator, "operator must not be null");
        properties = List.copyOf(properties);
        values = List.copyOf(values);
        if (properties.isEmpty() || properties.stream().anyMatch(StringUtils::isBlank)) {
            throw invalid("Filter properties must not be blank");
        }
        if (!operator.accepts(values.size())) {
            throw invalid("Operator " + operator + " does not accept " + values.size() + " value(s)");
        }
        if (operator == FilterOperator.CONTAINS && !(values.getFirst() instanceof String)) {
            throw invalid("Operator CONTAINS expects a text");
        }
        if (operator == FilterOperator.BETWEEN && isDescending(values.get(0), values.get(1))) {
            throw invalid("Operator BETWEEN expects the lower bound first");
        }
    }

    public static Filter of(String property, FilterOperator operator, Object... values) {
        return new Filter(List.of(property), operator, List.of(values));
    }

    /**
     * Returns the operand of a single-value operator.
     */
    public Object value() {
        return values.getFirst();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean isDescending(Object lower, Object upper) {
        return lower instanceof Comparable comparable && lower.getClass().isInstance(upper)
                && comparable.compareTo(upper) > 0;
    }

    private static BusinessException invalid(String message) {
        return BusinessException.of(ErrorCategory.VALIDATION, "FILTER_INVALID", message);
    }
}
