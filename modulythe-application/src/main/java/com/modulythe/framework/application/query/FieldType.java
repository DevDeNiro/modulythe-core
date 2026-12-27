package com.modulythe.framework.application.query;

import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Function;

/**
 * Type of a filterable field: converts the raw request values into the type of the filtered property.
 *
 * @param <T> the property type
 */
public final class FieldType<T> {

    public static final FieldType<String> STRING = new FieldType<>("a text", Function.identity());
    public static final FieldType<Boolean> BOOLEAN = new FieldType<>("true or false", FieldType::parseBoolean);
    public static final FieldType<Long> LONG = new FieldType<>("an integer", Long::valueOf);
    public static final FieldType<BigDecimal> DECIMAL = new FieldType<>("a decimal number", BigDecimal::new);
    public static final FieldType<LocalDate> DATE = new FieldType<>("a date (2026-12-31)", LocalDate::parse);
    public static final FieldType<LocalDateTime> DATE_TIME =
            new FieldType<>("a date-time (2026-12-31T23:59:00)", LocalDateTime::parse);
    public static final FieldType<Instant> INSTANT = new FieldType<>("an instant (2026-12-31T23:59:00Z)", Instant::parse);
    public static final FieldType<java.util.UUID> UUID = new FieldType<>("a UUID", java.util.UUID::fromString);

    private final String description;
    private final Function<String, T> parser;

    private FieldType(String description, Function<String, T> parser) {
        this.description = description;
        this.parser = parser;
    }

    /**
     * Type of an enum property; values are matched ignoring case.
     */
    public static <E extends Enum<E>> FieldType<E> enumOf(Class<E> type) {
        return new FieldType<>("one of " + Arrays.toString(type.getEnumConstants()),
                value -> Enum.valueOf(type, value.toUpperCase(Locale.ROOT)));
    }

    /**
     * @throws BusinessException of category {@link ErrorCategory#VALIDATION} if the value does not match the type
     */
    T parse(String field, String rawValue) {
        try {
            return parser.apply(rawValue.strip());
        } catch (RuntimeException e) {
            throw BusinessException.of(ErrorCategory.VALIDATION, "FILTER_VALUE_INVALID",
                    "Filter '" + field + "' expects " + description);
        }
    }

    private static Boolean parseBoolean(String value) {
        if ("true".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return Boolean.valueOf(value);
        }
        throw new IllegalArgumentException("Not a boolean");
    }
}
