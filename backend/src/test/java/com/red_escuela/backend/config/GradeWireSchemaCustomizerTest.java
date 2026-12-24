package com.red_escuela.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GradeWireSchemaCustomizerTest {

    @Test
    void givenAListOfGrades_whenCustomised_thenItemsBecomeNumbersAndNoDanglingRefRemains() {
        Schema<?> gradeRef = new Schema<>().$ref("#/components/schemas/Grade");
        ArraySchema grades = new ArraySchema().items(gradeRef);
        ObjectSchema request = new ObjectSchema();
        request.addProperty("grades", grades);
        request.addProperty("single", new Schema<>().$ref("#/components/schemas/Grade"));
        OpenAPI openApi = new OpenAPI().components(new Components()
                .addSchemas("Grade", new ObjectSchema())
                .addSchemas("Request", request));

        new GradeWireSchemaCustomizer().customise(openApi);

        Schema<?> customised = openApi.getComponents().getSchemas().get("Request");
        assertThat(((ArraySchema) customised.getProperties().get("grades")).getItems()).isInstanceOf(NumberSchema.class);
        assertThat(customised.getProperties().get("single")).isInstanceOf(NumberSchema.class);
        assertThat(openApi.getComponents().getSchemas()).doesNotContainKey("Grade");
    }
    @Test
    void givenNullableGradeProperties_whenCustomised_thenTheNumberKeepsTheNullType() {
        Schema<?> nullableRef = new Schema<>().$ref("#/components/schemas/Grade");
        nullableRef.setTypes(java.util.Set.of("null"));
        Schema<?> nullableItem = new Schema<>().$ref("#/components/schemas/Grade");
        nullableItem.setTypes(java.util.Set.of("null"));
        ObjectSchema request = new ObjectSchema();
        request.addProperty("optional", nullableRef);
        request.addProperty("grades", new ArraySchema().items(nullableItem));
        OpenAPI openApi = new OpenAPI().components(new Components()
                .addSchemas("Grade", new ObjectSchema())
                .addSchemas("Request", request));

        new GradeWireSchemaCustomizer().customise(openApi);

        Schema<?> customised = openApi.getComponents().getSchemas().get("Request");
        assertThat(customised.getProperties().get("optional").getTypes()).containsExactlyInAnyOrder("number", "null");
        assertThat(((ArraySchema) customised.getProperties().get("grades")).getItems().getTypes()).containsExactlyInAnyOrder("number", "null");
    }
}
