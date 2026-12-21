package com.red_escuela.backend.platform.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.FileStore;
import java.nio.file.Path;
import java.util.Optional;

@Component
public class DataDiskReader {

    private static final Logger log = LoggerFactory.getLogger(DataDiskReader.class);

    public record DiskBytes(long total, long free) {
    }

    private final Path dataPath;

    public DataDiskReader(@Value("${app.platform.panel-client.data-path:/}") String dataPath) {
        this.dataPath = Path.of(dataPath);
    }

    public Optional<DiskBytes> read() {
        try {
            FileStore store = Files.getFileStore(dataPath);
            return Optional.of(new DiskBytes(store.getTotalSpace(), store.getUsableSpace()));
        } catch (IOException | RuntimeException failure) {
            log.debug("No se pudo leer el disco de datos: {}", failure.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
