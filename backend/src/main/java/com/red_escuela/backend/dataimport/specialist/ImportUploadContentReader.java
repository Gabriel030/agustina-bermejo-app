package com.red_escuela.backend.dataimport.specialist;

import com.red_escuela.backend.dataimport.exception.ImportFileTooLargeException;
import com.red_escuela.backend.dataimport.exception.ImportFileUnreadableException;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.stereotype.Component;

@Component
public class ImportUploadContentReader {
    private final DataImportProperties properties;

    public ImportUploadContentReader(DataImportProperties properties) {
        this.properties = properties;
    }

    public byte[] read(InputStream source) {
        long maxBytes = properties.maxFileBytes();
        try (source) {
            byte[] content = source.readNBytes(Math.toIntExact(maxBytes + 1));
            if (content.length > maxBytes) {
                throw new ImportFileTooLargeException(maxBytes);
            }
            return content;
        } catch (IOException e) {
            throw new ImportFileUnreadableException();
        }
    }
}
