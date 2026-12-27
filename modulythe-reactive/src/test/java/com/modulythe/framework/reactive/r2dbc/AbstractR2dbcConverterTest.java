package com.modulythe.framework.reactive.r2dbc;

import org.junit.jupiter.api.Test;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.GenericConverter;
import org.springframework.core.convert.converter.GenericConverter.ConvertiblePair;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;

import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class AbstractR2dbcConverterTest {

    enum Status {
        ACTIVE("ACT"),
        INACTIVE("INA");

        private final String code;

        Status(String code) {
            this.code = code;
        }

        String code() {
            return code;
        }
    }

    static class StatusConverter extends AbstractR2dbcConverter<Status, String> {

        StatusConverter() {
            super(Status::code, Status.values());
        }
    }

    static class UnboundConverter<A, C> extends AbstractR2dbcConverter<A, C> {

        UnboundConverter(Function<A, C> toColumn) {
            super(toColumn);
        }
    }

    private static final TypeDescriptor ANY = TypeDescriptor.valueOf(Object.class);

    private final StatusConverter converter = new StatusConverter();

    @Test
    void writesTheColumnValueOfAnAttribute() {
        GenericConverter writing = converter.getWritingGenericConverter();

        assertThat(writing.getClass()).hasAnnotation(WritingConverter.class);
        assertThat(writing.getConvertibleTypes()).containsExactly(new ConvertiblePair(Status.class, String.class));
        assertThat(writing.convert(Status.ACTIVE, ANY, ANY)).isEqualTo("ACT");
        assertThat(writing.convert(null, ANY, ANY)).isNull();
    }

    @Test
    void readsTheAttributeOfAColumnValue() {
        GenericConverter reading = converter.getReadingGenericConverter();

        assertThat(reading.getClass()).hasAnnotation(ReadingConverter.class);
        assertThat(reading.getConvertibleTypes()).containsExactly(new ConvertiblePair(String.class, Status.class));
        assertThat(reading.convert("INA", ANY, ANY)).isEqualTo(Status.INACTIVE);
        assertThat(reading.convert(null, ANY, ANY)).isNull();
        assertThatIllegalArgumentException()
                .isThrownBy(() -> reading.convert("UNKNOWN", ANY, ANY))
                .withMessage("Unknown Status column value: UNKNOWN");
    }

    @Test
    void rejectsValuesSharingAColumnValue() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new AbstractR2dbcConverter<Status, String>(status -> "SAME", Status.values()) {
                });
    }

    @Test
    void requiresBoundTypeParameters() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new UnboundConverter<Status, String>(Status::code))
                .withMessageContaining("must bind the type parameters");
    }
}
