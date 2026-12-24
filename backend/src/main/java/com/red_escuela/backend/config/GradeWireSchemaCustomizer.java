package com.red_escuela.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class GradeWireSchemaCustomizer implements OpenApiCustomizer {

    static final String GRADE_SCHEMA = "Grade";
    private static final String GRADE_REF = "#/components/schemas/" + GRADE_SCHEMA;

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void customise(OpenAPI openApi) {
        if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
            return;
        }
        Map<String, Schema> schemas = openApi.getComponents().getSchemas();
        schemas.values().forEach(schema -> replaceGradeProperties(schema));
        schemas.remove(GRADE_SCHEMA);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void replaceGradeProperties(Schema<?> schema) {
        Map<String, Schema> properties = schema.getProperties();
        if (properties == null) {
            return;
        }
        properties.replaceAll((name, property) -> numberIfGrade(property));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Schema numberIfGrade(Schema property) {
        if (GRADE_REF.equals(property.get$ref())) {
            return new NumberSchema();
        }
        if (property.getItems() != null && GRADE_REF.equals(property.getItems().get$ref())) {
            property.setItems(new NumberSchema());
        }
        return property;
    }
}
