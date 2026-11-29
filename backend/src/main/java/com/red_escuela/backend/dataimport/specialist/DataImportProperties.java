package com.red_escuela.backend.dataimport.specialist;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

@Component
@ConfigurationProperties(prefix = "app.dataimport")
public class DataImportProperties {
    private static final DataSize MAX_SUPPORTED = DataSize.ofGigabytes(2);

    @Getter
    @Setter
    private DataSize maxFileSize = DataSize.ofMegabytes(5);
    private DataSize multipartLimit;

    public DataImportProperties() {
    }

    @Autowired
    public DataImportProperties(@Value("${spring.servlet.multipart.max-file-size:1MB}") DataSize multipartLimit) {
        this.multipartLimit = multipartLimit;
    }

    public long maxFileBytes() {
        return maxFileSize.toBytes();
    }

    @PostConstruct
    void requireValidLimit() {
        requireValidLimit(multipartLimit);
    }

    void requireValidLimit(DataSize multipartLimit) {
        if (maxFileSize == null || maxFileSize.toBytes() <= 0) {
            throw new IllegalStateException("app.dataimport.max-file-size debe ser mayor a cero");
        }
        if (maxFileSize.compareTo(MAX_SUPPORTED) >= 0) {
            throw new IllegalStateException("app.dataimport.max-file-size debe ser menor a 2GB");
        }
        if (multipartLimit != null && multipartLimit.toBytes() >= 0 && maxFileSize.compareTo(multipartLimit) > 0) {
            throw new IllegalStateException("app.dataimport.max-file-size no puede superar spring.servlet.multipart.max-file-size");
        }
    }
}
