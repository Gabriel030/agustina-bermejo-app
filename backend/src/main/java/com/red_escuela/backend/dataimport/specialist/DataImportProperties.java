package com.red_escuela.backend.dataimport.specialist;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

@Component
@ConfigurationProperties(prefix = "app.dataimport")
@Getter
@Setter
public class DataImportProperties {
    private DataSize maxFileSize = DataSize.ofMegabytes(5);

    public long maxFileBytes() {
        return maxFileSize.toBytes();
    }
}
