package com.red_escuela.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class MonetaryAdjustmentWireSchemaCustomizer implements OpenApiCustomizer {

    static final String NOMINAL_SCHEMA = "Nominal";
    static final String PROPORTIONAL_SCHEMA = "Proportional";
    static final String BASE_SCHEMA = "MonetaryAdjustment";
    private static final String MONEY_REF = "#/components/schemas/Money";
    private static final String TYPE_PROPERTY = "type";

    @Override
    @SuppressWarnings({"rawtypes"})
    public void customise(OpenAPI openApi) {
        if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
            return;
        }
        Map<String, Schema> schemas = openApi.getComponents().getSchemas();
        if (!schemas.containsKey(NOMINAL_SCHEMA) || !schemas.containsKey(PROPORTIONAL_SCHEMA)) {
            return;
        }
        schemas.put(NOMINAL_SCHEMA, nominalWireSchema());
        schemas.put(PROPORTIONAL_SCHEMA, proportionalWireSchema());
        schemas.remove(BASE_SCHEMA);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Schema nominalWireSchema() {
        Schema schema = new ObjectSchema();
        schema.addProperty(TYPE_PROPERTY, typeSchema("NOMINAL"));
        schema.addProperty("amount", new Schema().$ref(MONEY_REF));
        schema.setRequired(List.of(TYPE_PROPERTY, "amount"));
        return schema;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Schema proportionalWireSchema() {
        Schema schema = new ObjectSchema();
        schema.addProperty(TYPE_PROPERTY, typeSchema("PROPORTIONAL"));
        schema.addProperty("ratePercent", PercentageWireSchemaCustomizer.wireSchema());
        schema.setRequired(List.of(TYPE_PROPERTY, "ratePercent"));
        return schema;
    }

    private static Schema<String> typeSchema(String value) {
        StringSchema schema = new StringSchema();
        schema.setEnum(List.of(value));
        return schema;
    }
}
