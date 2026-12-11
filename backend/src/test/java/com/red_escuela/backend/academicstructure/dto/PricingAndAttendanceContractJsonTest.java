package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.testsupport.TermFixtures;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.attendance.dto.AttendanceHistoryResponse;
import com.red_escuela.backend.attendance.dto.AttendanceRiskResponse;
import com.red_escuela.backend.attendance.dto.RosterEntryResponse;
import com.red_escuela.backend.enrollment.dto.SubjectAttendanceSummaryResponse;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.InvalidPercentageException;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JsonTest
class PricingAndAttendanceContractJsonTest {

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode json(Object value) throws Exception {
        return objectMapper.readTree(objectMapper.writeValueAsString(value));
    }

    @Test
    void riskResponseExposesPointsUnderPercentNames() throws Exception {
        JsonNode node = json(new AttendanceRiskResponse(
                true, false, Percentage.ofPoints(new BigDecimal("25")), Percentage.ofPoints(new BigDecimal("25"))));

        assertThat(node.get("absencePercent").decimalValue()).isEqualByComparingTo("25");
        assertThat(node.get("maxAbsencePercent").decimalValue()).isEqualByComparingTo("25");
        assertThat(node.has("porcentajeAusentismo")).isFalse();
        assertThat(node.has("maxAbsencePercentage")).isFalse();
        assertThat(node.get("libre").asBoolean()).isFalse();
    }

    @Test
    void cycleSectionRequestReadsMaxAbsencePercentInPoints() throws Exception {
        var request = objectMapper.readValue(
                "{\"name\":\"A\",\"subjectId\":1,\"capacity\":20,\"maxAbsencePercent\":25}", CreateCycleSectionRequest.class);

        assertThat(request.maxAbsencePercent()).isEqualTo(Percentage.ofPoints(new BigDecimal("25")));
    }

    @Test
    void cycleSectionRequestWithoutMaxAbsencePercentLeavesItNull() throws Exception {
        var request = objectMapper.readValue("{\"name\":\"A\",\"subjectId\":1,\"capacity\":20}", CreateCycleSectionRequest.class);

        assertThat(request.maxAbsencePercent()).isNull();
    }

    @Test
    void cycleSectionRequestRejectsMaxAbsencePercentAbove100() {
        assertThatThrownBy(() -> objectMapper.readValue(
                "{\"name\":\"A\",\"subjectId\":1,\"capacity\":20,\"maxAbsencePercent\":120}", CreateCycleSectionRequest.class))
                .hasRootCauseInstanceOf(InvalidPercentageException.class);
    }

    @Test
    void rosterHistoryAndSummaryExposeAttendancePercentInPoints() throws Exception {
        Percentage half = Percentage.ofFraction(new BigDecimal("0.5"));

        com.red_escuela.backend.attendance.dto.AttendanceStandingResponse standing =
                new com.red_escuela.backend.attendance.dto.AttendanceStandingResponse(4, 2, 1, half, half, 2, 0, true);
        JsonNode roster = json(new RosterEntryResponse(1L, 2L, "Ana", "30", 1, half, false, 4, half, 1, half, 0, standing, 2, "2020-1C"));
        JsonNode history = json(new AttendanceHistoryResponse.StudentHistoryRow(2L, "Ana", Map.of(), half));
        JsonNode summary = json(new SubjectAttendanceSummaryResponse("Matematica", half));

        assertThat(roster.get("attendancePercent").decimalValue()).isEqualByComparingTo("50");
        assertThat(history.get("attendancePercent").decimalValue()).isEqualByComparingTo("50");
        assertThat(summary.get("attendancePercent").decimalValue()).isEqualByComparingTo("50");
        assertThat(roster.has("attendancePercentage")).isFalse();
        assertThat(roster.get("absenceStanding").get("absencePercent").decimalValue()).isEqualByComparingTo("50");
        assertThat(roster.get("absenceStanding").get("exceedsAbsenceLimit").asBoolean()).isTrue();
        assertThat(roster.get("absenceStanding").get("pendingJustificationAbsences").asLong()).isEqualTo(1);
    }

    @Test
    void courseAndProgramPricesAreMoneyObjects() throws Exception {
        Course course = Course.builder().name("Curso").term(TermFixtures.newTerm()).currency(Currency.USD).build();
        Program program = Program.builder().name("Carrera").currency(Currency.ARS).build();

        JsonNode courseJson = json(CourseResponse.from(course, Money.of(new BigDecimal("18000"), Currency.USD)));
        JsonNode programJson = json(ProgramResponse.from(program, Money.of(new BigDecimal("45000"), Currency.ARS), Money.of(new BigDecimal("30000"), Currency.ARS)));

        assertThat(courseJson.get("price")).isEqualTo(json(Money.of(new BigDecimal("18000"), Currency.USD)));
        assertThat(programJson.get("price").get("amount").asString("")).isEqualTo("45000.00");
        assertThat(programJson.get("price").get("currency").asString("")).isEqualTo("ARS");
        assertThat(programJson.get("enrollmentFeeAmount").get("amount").asString("")).isEqualTo("30000.00");
    }

    @Test
    void courseWithoutPriceSerializesNull() throws Exception {
        Course course = Course.builder().name("Curso").term(TermFixtures.newTerm()).build();

        assertThat(json(CourseResponse.from(course, null)).get("price").isNull()).isTrue();
    }

    @Test
    void priceRequestsReadMoneyObjects() throws Exception {
        CreateProgramRequest request = objectMapper.readValue(
                "{\"name\":\"X\",\"totalYears\":3,\"price\":{\"amount\":\"45000\",\"currency\":\"USD\"},"
                        + "\"enrollmentFeeAmount\":{\"amount\":\"100\",\"currency\":\"USD\"},\"totalCreditsRequired\":0}",
                CreateProgramRequest.class);

        assertThat(request.price()).isEqualTo(Money.of(new BigDecimal("45000"), Currency.USD));
        assertThat(request.enrollmentFeeAmount()).isEqualTo(Money.of(new BigDecimal("100"), Currency.USD));
    }
}
