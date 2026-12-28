package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.specialist.GradingRuleSimulator;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SimulateGradingRuleSetService;
import com.red_escuela.backend.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.red_escuela.backend.shared.serialization.ValueObjectJacksonModule;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GradingRuleSimulationControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SimulateGradingRuleSetService useCase = new SimulateGradingRuleSetService(new GradingRuleSimulator());
        mockMvc = MockMvcBuilders.standaloneSetup(new GradingRuleSimulationController(useCase))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().addModule(new ValueObjectJacksonModule()).build()))
                .build();
    }

    private String body(String examGrades, String courseworkGrades, boolean overdueDebt) {
        return """
                {"examCountExpected":2,"courseworkCountExpected":1,"hasFinal":true,
                 "minRegularGrade":4,"minApprovalGrade":7,"promotionMinGrade":7,
                 "examGrades":%s,"courseworkGrades":%s,
                 "overdueDebt":%s,"documentsComplete":true,"requirementsPending":false,"freeByAbsences":false}
                """.formatted(examGrades, courseworkGrades, overdueDebt);
    }

    @Test
    void givenPromotingGrades_whenSimulated_thenAnswersPromotesWithTheAppliedRule() throws Exception {
        mockMvc.perform(post("/grading-rule-sets/simulations").contentType(MediaType.APPLICATION_JSON).content(body("[8,9]", "[5]", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(false))
                .andExpect(jsonPath("$.condition").value("PROMOTES"))
                .andExpect(jsonPath("$.finalGrade").value(8.5))
                .andExpect(jsonPath("$.appliedRuleName").value("Promociona con todos los parciales"));
    }

    @Test
    void givenPromotingGradesAndOverdueDebt_whenSimulated_thenTheConditionIsConditionalPromotion() throws Exception {
        mockMvc.perform(post("/grading-rule-sets/simulations").contentType(MediaType.APPLICATION_JSON).content(body("[8,9]", "[5]", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.condition").value("PROMOTION_CONDITIONAL"));
    }

    @Test
    void givenAMissingExam_whenSimulated_thenAnswersPendingAndNamesWhatIsMissing() throws Exception {
        mockMvc.perform(post("/grading-rule-sets/simulations").contentType(MediaType.APPLICATION_JSON).content(body("[8,null]", "[5]", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(true))
                .andExpect(jsonPath("$.missing[0]").value("Parcial 2"))
                .andExpect(jsonPath("$.condition").doesNotExist());
    }

    @Test
    void givenMoreExamGradesThanTheLimit_whenSimulated_thenIsRejected() throws Exception {
        mockMvc.perform(post("/grading-rule-sets/simulations").contentType(MediaType.APPLICATION_JSON).content(body("[8,8,8,8,8]", "[5]", false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenTheSameRequestTwice_whenSimulated_thenAnswersTheSame() throws Exception {
        String first = mockMvc.perform(post("/grading-rule-sets/simulations").contentType(MediaType.APPLICATION_JSON).content(body("[6,9]", "[5]", false)))
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(post("/grading-rule-sets/simulations").contentType(MediaType.APPLICATION_JSON).content(body("[6,9]", "[5]", false)))
                .andReturn().getResponse().getContentAsString();

        assertThat(second).isEqualTo(first);
    }
}
