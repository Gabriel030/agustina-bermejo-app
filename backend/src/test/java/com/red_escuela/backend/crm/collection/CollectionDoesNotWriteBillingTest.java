package com.red_escuela.backend.crm.collection;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CollectionDoesNotWriteBillingTest {

    private static final Path SOURCE = Path.of("src/main/java/com/red_escuela/backend/crm/collection");
    private static final Pattern BILLING_IMPORT = Pattern.compile("import\\s+com\\.red_escuela\\.backend\\.billing\\.([\\w.]+);");
    private static final Pattern DIRECT_SQL = Pattern.compile("JdbcTemplate|EntityManager|NamedParameterJdbcTemplate|@Modifying|nativeQuery");

    private List<Path> sources() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCE)) {
            return files.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    @Test
    void collectionOnlyTouchesBillingThroughItsReadOnlyApi() throws IOException {
        List<String> allowed = List.of("api.OverdueContactRoster", "api.OverdueContactEntry", "api.StudentPaymentsReceivedQuery");
        for (Path source : sources()) {
            var matcher = BILLING_IMPORT.matcher(Files.readString(source));
            while (matcher.find()) {
                assertThat(allowed).as(source + " imports billing." + matcher.group(1)).contains(matcher.group(1));
            }
        }
    }

    @Test
    void collectionHasNoDirectSqlOrBillingRepositories() throws IOException {
        for (Path source : sources()) {
            String content = Files.readString(source);
            assertThat(DIRECT_SQL.matcher(content).find()).as(source.toString()).isFalse();
        }
    }

    @Test
    void thePaymentsReadModelOfBillingOnlySelects() throws IOException {
        Path query = Path.of("src/main/java/com/red_escuela/backend/billing/api/StudentPaymentsReceivedQuery.java");
        String content = Files.readString(query).toLowerCase();
        assertThat(content).doesNotContain("insert into").doesNotContain("update ").doesNotContain("delete from")
                .doesNotContain("@modifying");
    }
}
