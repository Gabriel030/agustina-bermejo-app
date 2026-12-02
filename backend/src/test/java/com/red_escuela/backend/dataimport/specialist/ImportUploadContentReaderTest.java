package com.red_escuela.backend.dataimport.specialist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.dataimport.exception.ImportFileTooLargeException;
import com.red_escuela.backend.dataimport.exception.ImportFileUnreadableException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

class ImportUploadContentReaderTest {

    private final ImportUploadContentReader reader = new ImportUploadContentReader(propertiesWithLimit(10));

    @Test
    void contentUnderTheLimitIsReturnedWhole() {
        byte[] content = "abcde".getBytes();

        assertThat(reader.read(new ByteArrayInputStream(content))).isEqualTo(content);
    }

    @Test
    void contentExactlyAtTheLimitIsAccepted() {
        byte[] content = new byte[10];

        assertThat(reader.read(new ByteArrayInputStream(content))).hasSize(10);
    }

    @Test
    void contentOneByteOverTheLimitIsRejected() {
        byte[] content = new byte[11];

        assertThatThrownBy(() -> reader.read(new ByteArrayInputStream(content)))
                .isInstanceOf(ImportFileTooLargeException.class);
    }

    @Test
    void emptyContentIsReturnedEmpty() {
        assertThat(reader.read(new ByteArrayInputStream(new byte[0]))).isEmpty();
    }

    @Test
    void readFailureIsReportedAsUnreadableFile() {
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("boom");
            }
        };

        assertThatThrownBy(() -> reader.read(broken)).isInstanceOf(ImportFileUnreadableException.class);
    }

    @Test
    void defaultLimitIsFiveMegabytes() {
        assertThat(new DataImportProperties().getMaxFileSize()).isEqualTo(DataSize.ofMegabytes(5));
    }

    private static DataImportProperties propertiesWithLimit(long bytes) {
        DataImportProperties properties = new DataImportProperties();
        properties.setMaxFileSize(DataSize.ofBytes(bytes));
        return properties;
    }
}
