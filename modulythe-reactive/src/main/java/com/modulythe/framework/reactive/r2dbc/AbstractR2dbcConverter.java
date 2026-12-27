package com.modulythe.framework.reactive.r2dbc;

import org.jspecify.annotations.Nullable;
import org.springframework.core.GenericTypeResolver;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.GenericConverter;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Maps a closed set of attribute values, typically an enum, to column values and back, for Spring Data R2DBC.
 *
 * <pre>{@code
 * class StatusConverter extends AbstractR2dbcConverter<Status, String> {
 *     StatusConverter() {
 *         super(Status::code, Status.values());
 *     }
 * }
 *
 * R2dbcCustomConversions.of(PostgresDialect.INSTANCE,
 *         List.of(converter.getWritingGenericConverter(), converter.getReadingGenericConverter()));
 * }</pre>
 *
 * @param <A> the attribute type
 * @param <C> the column type
 */
public abstract class AbstractR2dbcConverter<A, C> {

    private final Function<? super A, ? extends C> toColumn;
    private final Map<C, A> attributes;
    private final Class<?> attributeType;
    private final Class<?> columnType;

    /**
     * @param toColumn the column value of an attribute value
     * @param values   every attribute value, each with its own column value
     * @throws IllegalStateException if two values share a column value or the subclass does not bind the type
     *                               parameters
     */
    @SafeVarargs
    protected AbstractR2dbcConverter(Function<? super A, ? extends C> toColumn, A... values) {
        this.toColumn = toColumn;
        Map<C, A> attributesByColumn = new HashMap<>();
        for (A value : values) {
            C column = toColumn.apply(value);
            if (Objects.nonNull(attributesByColumn.put(column, value))) {
                throw new IllegalStateException("Several values have the column value " + column);
            }
        }
        this.attributes = Map.copyOf(attributesByColumn);
        Class<?>[] types = GenericTypeResolver.resolveTypeArguments(getClass(), AbstractR2dbcConverter.class);
        if (Objects.isNull(types)) {
            throw new IllegalStateException(
                    getClass().getName() + " must bind the type parameters of AbstractR2dbcConverter");
        }
        this.attributeType = types[0];
        this.columnType = types[1];
    }

    /**
     * Returns the converter from attribute values to column values.
     */
    public GenericConverter getWritingGenericConverter() {
        return new Writing();
    }

    /**
     * Returns the converter from column values to attribute values, which rejects unknown column values with an
     * {@link IllegalArgumentException}.
     */
    public GenericConverter getReadingGenericConverter() {
        return new Reading();
    }

    @WritingConverter
    private final class Writing implements GenericConverter {

        @Override
        public Set<ConvertiblePair> getConvertibleTypes() {
            return Set.of(new ConvertiblePair(attributeType, columnType));
        }

        @Override
        @SuppressWarnings("unchecked")
        public @Nullable Object convert(@Nullable Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
            return Objects.isNull(source) ? null : toColumn.apply((A) source);
        }
    }

    @ReadingConverter
    private final class Reading implements GenericConverter {

        @Override
        public Set<ConvertiblePair> getConvertibleTypes() {
            return Set.of(new ConvertiblePair(columnType, attributeType));
        }

        @Override
        public @Nullable Object convert(@Nullable Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
            if (Objects.isNull(source)) {
                return null;
            }
            A attribute = attributes.get(source);
            if (Objects.isNull(attribute)) {
                throw new IllegalArgumentException(
                        "Unknown " + attributeType.getSimpleName() + " column value: " + source);
            }
            return attribute;
        }
    }
}
