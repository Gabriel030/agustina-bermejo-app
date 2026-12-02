package com.red_escuela.backend.dataimport.specialist;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

class DataImportPropertiesTest {

    private static final DataSize MULTIPART_LIMIT = DataSize.ofMegabytes(5);

    @Test
    void limitEqualToTheMultipartLimitIsAccepted() {
        assertThatCode(() -> propertiesWith(DataSize.ofMegabytes(5)).requireValidLimit(MULTIPART_LIMIT))
                .doesNotThrowAnyException();
    }

    @Test
    void limitAboveTheMultipartLimitIsRejected() {
        assertThatThrownBy(() -> propertiesWith(DataSize.ofBytes(MULTIPART_LIMIT.toBytes() + 1)).requireValidLimit(MULTIPART_LIMIT))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void limitOfTwoGigabytesIsRejected() {
        assertThatThrownBy(() -> propertiesWith(DataSize.ofGigabytes(2)).requireValidLimit(DataSize.ofGigabytes(3)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void limitJustBelowTwoGigabytesIsAccepted() {
        assertThatCode(() -> propertiesWith(DataSize.ofBytes(DataSize.ofGigabytes(2).toBytes() - 1))
                .requireValidLimit(DataSize.ofGigabytes(3))).doesNotThrowAnyException();
    }

    @Test
    void zeroLimitIsRejected() {
        assertThatThrownBy(() -> propertiesWith(DataSize.ofBytes(0)).requireValidLimit(MULTIPART_LIMIT))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unlimitedMultipartDoesNotConstrainTheLimit() {
        assertThatCode(() -> propertiesWith(DataSize.ofMegabytes(50)).requireValidLimit(DataSize.ofBytes(-1)))
                .doesNotThrowAnyException();
    }

    private static DataImportProperties propertiesWith(DataSize limit) {
        DataImportProperties properties = new DataImportProperties();
        properties.setMaxFileSize(limit);
        return properties;
    }
}
