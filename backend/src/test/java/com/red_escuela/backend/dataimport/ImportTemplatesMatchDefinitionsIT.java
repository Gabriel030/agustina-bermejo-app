package com.red_escuela.backend.dataimport;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.dataimport.domain.ImportEntityType;
import com.red_escuela.backend.dataimport.specialist.ImportEntityDefinition;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ImportTemplatesMatchDefinitionsIT extends AbstractIntegrationTest {
    @Autowired
    private List<ImportEntityDefinition> definitions;

    @Test
    void everyEntityTypeHasADefinition() {
        assertThat(definitions).extracting(ImportEntityDefinition::type)
                .containsExactlyInAnyOrder(ImportEntityType.values());
    }

    @Test
    void templateHeaderMatchesTheDefinitionColumnsAndExampleRowsHaveTheSameWidth() throws IOException {
        for (ImportEntityDefinition definition : definitions) {
            List<String> lines = templateLines(definition.type());
            assertThat(lines).as(definition.type().name()).hasSizeGreaterThanOrEqualTo(2);
            assertThat(Arrays.asList(lines.get(0).split(",", -1))).as(definition.type().name())
                    .isEqualTo(definition.columns());
            for (String row : lines.subList(1, lines.size())) {
                assertThat(row.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1)).as(definition.type() + ": " + row)
                        .hasSize(definition.columns().size());
            }
        }
    }

    @Test
    void sectionEnrollmentTemplateShowsAFreeSubject() throws IOException {
        assertThat(templateLines(ImportEntityType.SECTION_ENROLLMENTS)).anyMatch(row -> row.contains(",FREE,"));
    }

    @Test
    void personTemplateShowsALegacyFile() throws IOException {
        assertThat(templateLines(ImportEntityType.PERSONS).get(0)).contains(",legacyFile,");
        assertThat(templateLines(ImportEntityType.PERSONS)).anyMatch(row -> row.contains(",L-4471,"));
    }

    private List<String> templateLines(ImportEntityType type) throws IOException {
        try (InputStream stream = new ClassPathResource("dataimport/templates/" + type.name() + ".csv").getInputStream()) {
            return Arrays.stream(new String(stream.readAllBytes(), StandardCharsets.UTF_8).split("\\R"))
                    .filter(line -> !line.isBlank()).toList();
        }
    }
}
