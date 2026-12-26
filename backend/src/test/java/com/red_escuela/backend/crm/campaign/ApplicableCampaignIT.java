package com.red_escuela.backend.crm.campaign;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountCostEstimate;
import com.red_escuela.backend.shared.module.DiscountCostQuery;
import com.red_escuela.backend.shared.module.DiscountDefinitionKind;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.JdbcCurriculumPlans;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class ApplicableCampaignIT extends AbstractOverdueContactIT {

    private static final long SMALL_PROMOTION = 8301L;
    private static final long BIG_PROMOTION = 8302L;
    private static final String PROGRAM_NAME = "Carrera aplicable";
    private static final String OTHER_PROGRAM_NAME = "Otra carrera aplicable";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DiscountCatalogPort catalogPort;

    private String director;
    private String teacher;
    private long programId;
    private long otherProgramId;
    private long cohortId;

    @BeforeEach
    void seed() throws Exception {
        cleanCampaigns();
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(LocalDate.of(2030, 4, 10), LocalTime.of(10, 0)));
        director = "Bearer " + jwtService.generateAccessToken(newPerson("director", "DIRECTOR"));
        teacher = "Bearer " + jwtService.generateAccessToken(newPerson("docente", "DOCENTE"));
        programId = insertProgram(PROGRAM_NAME);
        otherProgramId = insertProgram(OTHER_PROGRAM_NAME);
        cohortId = JdbcCurriculumPlans.openCohortIdOf(jdbc, programId);
        stubDefinition(SMALL_PROMOTION);
        stubDefinition(BIG_PROMOTION);
        doAnswer(invocation -> {
            long definitionId = invocation.<DiscountCostQuery>getArgument(0).discountDefinitionId();
            String amount = definitionId == BIG_PROMOTION ? "300.00" : "100.00";
            return DiscountCostEstimate.estimated(Money.of(new BigDecimal(amount), Currency.ARS));
        }).when(catalogPort).estimateCost(any());
    }

    @AfterEach
    void cleanCampaigns() {
        jdbc.update("delete from campaign_enrollment_reservation");
        jdbc.update("delete from campaign_conversion");
        jdbc.update("delete from prospect_campaign_attribution");
        jdbc.update("delete from campaign");
        jdbc.update("delete from program_cohort where program_id in (select id from program where name in (?, ?))", PROGRAM_NAME, OTHER_PROGRAM_NAME);
        jdbc.update("delete from curriculum_plan where program_id in (select id from program where name in (?, ?))", PROGRAM_NAME, OTHER_PROGRAM_NAME);
        jdbc.update("delete from program where name in (?, ?)", PROGRAM_NAME, OTHER_PROGRAM_NAME);
    }

    private long insertProgram(String name) {
        return jdbc.queryForObject("insert into program (name, total_years, total_credits_required, currency, status) values (?, 3, 0, 'ARS', 'ACTIVE') returning id", Long.class, name);
    }

    private void stubDefinition(long id) {
        DiscountDefinitionSummary summary = new DiscountDefinitionSummary(id, "Definición " + id, DiscountDefinitionKind.COHORT_PROMOTION, false,
                Optional.empty(), Optional.empty());
        doReturn(Optional.of(summary)).when(catalogPort).findDefinition(id);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private long activeCampaign(long definitionId, long forProgramId, Long forCohortId, String to) throws Exception {
        String cohortPart = forCohortId == null ? "" : ",\"programCohortId\":" + forCohortId;
        String body = "{\"name\":\"Campaña " + definitionId + "\",\"discountDefinitionId\":" + definitionId + ",\"programId\":" + forProgramId + cohortPart
                + ",\"validFrom\":\"2030-03-01\",\"validTo\":\"" + to + "\",\"channels\":[\"PROSPECT_CARD\",\"COMMUNICATION\"]}";
        String response = send(post("/campaigns"), director, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long campaignId = objectMapper.readTree(response).get("id").asLong();
        send(post("/campaigns/" + campaignId + "/activate"), director, null).andExpect(status().isOk());
        return campaignId;
    }

    private void attribute(long campaignId, Student prospect) throws Exception {
        send(post("/campaigns/" + campaignId + "/attributions"), director, "{\"prospectId\":" + prospect.getId() + ",\"channel\":\"PROSPECT_CARD\"}")
                .andExpect(status().isOk());
    }

    private ResultActions applicable(String query, String token) throws Exception {
        return send(get("/campaigns/applicable" + (query.startsWith("by-programs") ? "/" : "?") + query), token, null);
    }

    @Test
    void givenTwoAttributedCampaigns_whenFindingForProspect_thenOnlyTheHighestBenefitIsReturned() throws Exception {
        long small = activeCampaign(SMALL_PROMOTION, programId, null, "2030-06-30");
        long big = activeCampaign(BIG_PROMOTION, programId, null, "2030-06-30");
        Student prospect = newStudent();
        attribute(small, prospect);
        attribute(big, prospect);

        applicable("prospectId=" + prospect.getId() + "&programId=" + programId, director).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(big))
                .andExpect(jsonPath("$.estimatedAnnualBenefit.amount").value(300.0));
    }

    @Test
    void givenCampaignNotAttributedToProspect_whenFindingForProspect_thenNoContent() throws Exception {
        activeCampaign(BIG_PROMOTION, programId, null, "2030-06-30");

        applicable("prospectId=" + newStudent().getId() + "&programId=" + programId, director).andExpect(status().isNoContent());
    }

    @Test
    void givenCampaignOfOtherProgram_whenFindingForProspect_thenNoContent() throws Exception {
        long other = activeCampaign(BIG_PROMOTION, otherProgramId, null, "2030-06-30");
        Student prospect = newStudent();
        attribute(other, prospect);

        applicable("prospectId=" + prospect.getId() + "&programId=" + programId, director).andExpect(status().isNoContent());
    }

    @Test
    void givenCampaignOfOtherCohort_whenFindingForProspectAndCohort_thenNoContent() throws Exception {
        long cohortCampaign = activeCampaign(BIG_PROMOTION, programId, cohortId, "2030-06-30");
        Student prospect = newStudent();
        attribute(cohortCampaign, prospect);

        applicable("prospectId=" + prospect.getId() + "&programId=" + programId + "&cohortId=" + (cohortId + 999), director)
                .andExpect(status().isNoContent());
        applicable("prospectId=" + prospect.getId() + "&programId=" + programId + "&cohortId=" + cohortId, director)
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(cohortCampaign));
    }

    @Test
    void givenEndedCampaign_whenFindingForProspect_thenItIsIgnored() throws Exception {
        long campaignId = activeCampaign(BIG_PROMOTION, programId, null, "2030-06-30");
        Student prospect = newStudent();
        attribute(campaignId, prospect);
        send(post("/campaigns/" + campaignId + "/end"), director, null).andExpect(status().isOk());

        applicable("prospectId=" + prospect.getId() + "&programId=" + programId, director).andExpect(status().isNoContent());
    }

    @Test
    void givenNoProspect_whenFindingForOffering_thenHighestBenefitActiveCampaignIsReturned() throws Exception {
        activeCampaign(SMALL_PROMOTION, programId, null, "2030-06-30");
        long big = activeCampaign(BIG_PROMOTION, programId, null, "2030-06-30");

        applicable("programId=" + programId, director).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(big));
        applicable("programId=" + otherProgramId, director).andExpect(status().isNoContent());
    }

    @Test
    void givenUserWithoutReadPermission_whenFindingApplicable_thenForbidden() throws Exception {
        applicable("programId=" + programId, teacher).andExpect(status().isForbidden());
    }

    @Test
    void givenCampaignsOnTwoProgramsAndOneWithout_whenFindingByPrograms_thenBestPerProgramAndEmptyOnesOmitted() throws Exception {
        activeCampaign(SMALL_PROMOTION, programId, null, "2030-06-30");
        long big = activeCampaign(BIG_PROMOTION, programId, null, "2030-06-30");
        long otherCampaign = activeCampaign(SMALL_PROMOTION, otherProgramId, null, "2030-06-30");
        long withoutCampaignProgram = insertProgram("Carrera sin campaña");

        applicable("by-programs?programIds=" + programId + "," + otherProgramId + "," + withoutCampaignProgram, director)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].programId").value(programId))
                .andExpect(jsonPath("$[0].campaign.id").value(big))
                .andExpect(jsonPath("$[1].programId").value(otherProgramId))
                .andExpect(jsonPath("$[1].campaign.id").value(otherCampaign));
        jdbc.update("delete from program where id = ?", withoutCampaignProgram);
    }

    @Test
    void givenEndedAndExpiredCampaigns_whenFindingByPrograms_thenTheyAreIgnored() throws Exception {
        long ended = activeCampaign(BIG_PROMOTION, programId, null, "2030-06-30");
        send(post("/campaigns/" + ended + "/end"), director, null).andExpect(status().isOk());
        jdbc.update("update campaign set valid_to = '2030-04-01' where id in (select id from campaign where status = 'ACTIVE')");
        activeCampaign(SMALL_PROMOTION, otherProgramId, null, "2030-06-30");
        jdbc.update("update campaign set valid_to = '2030-04-01' where program_id = ?", otherProgramId);

        applicable("by-programs?programIds=" + programId + "," + otherProgramId, director).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void givenUserWithoutReadPermission_whenFindingByPrograms_thenForbidden() throws Exception {
        applicable("by-programs?programIds=" + programId, teacher).andExpect(status().isForbidden());
    }
}
