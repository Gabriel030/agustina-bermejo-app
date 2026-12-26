package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetNotFoundException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRevisionMismatchException;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CopyGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CreateGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.GetGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.ListGradingRuleSetsUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.PublishGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.RetireGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftUseCase;
import com.red_escuela.backend.shared.exception.GlobalExceptionHandler;
import com.red_escuela.backend.shared.serialization.ValueObjectJacksonModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GradingRuleSetControllerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 24, 10, 0);

    private final ListGradingRuleSetsUseCase listUseCase = mock(ListGradingRuleSetsUseCase.class);
    private final GetGradingRuleSetUseCase getUseCase = mock(GetGradingRuleSetUseCase.class);
    private final CreateGradingRuleSetUseCase createUseCase = mock(CreateGradingRuleSetUseCase.class);
    private final SaveGradingRuleSetDraftUseCase saveDraftUseCase = mock(SaveGradingRuleSetDraftUseCase.class);
    private final PublishGradingRuleSetUseCase publishUseCase = mock(PublishGradingRuleSetUseCase.class);
    private final CopyGradingRuleSetUseCase copyUseCase = mock(CopyGradingRuleSetUseCase.class);
    private final RetireGradingRuleSetUseCase retireUseCase = mock(RetireGradingRuleSetUseCase.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        GradingRuleSetController controller = new GradingRuleSetController(
                listUseCase, getUseCase, createUseCase, saveDraftUseCase, publishUseCase, copyUseCase, retireUseCase);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().addModule(new ValueObjectJacksonModule()).build()))
                .build();
    }

    private static GradingRuleSetDetailResponse detail(long id, GradingRuleSetStatus status) {
        return new GradingRuleSetDetailResponse(id, "Conjunto", GradingRuleFamily.GRADES, status, 3L, 1L, NOW, 1L, NOW, null, null);
    }

    private static final String VALID_DRAFT = """
            {"name":"Conjunto","revision":3,"rules":[
              {"name":"Parcial desaprobado","connector":"OR","outcome":"FAILED",
               "conditions":[{"instance":{"kind":"EXAM","number":1},"operator":"LESS","threshold":4}],"finalGradeFrom":[]},
              {"name":"Regular","connector":"AND","outcome":"GOES_TO_FINAL","conditions":[],"finalGradeFrom":[]}]}
            """;

    @Test
    void givenStoredSets_whenListed_thenAnswersTheSummaries() throws Exception {
        when(listUseCase.listGradingRuleSets(GradingRuleSetFilter.all())).thenReturn(List.of(
                new GradingRuleSetSummaryResponse(null, "Plantilla por defecto del sistema", true, GradingRuleSetStatus.ACTIVE, 1, null, null, null, GradingRuleFamily.GRADES)));

        mockMvc.perform(get("/grading-rule-sets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].systemDefault").value(true))
                .andExpect(jsonPath("$[0].id").doesNotExist());
    }

    @Test
    void givenAnUnknownSet_whenFetched_thenAnswersNotFound() throws Exception {
        when(getUseCase.getGradingRuleSet(9L)).thenThrow(GradingRuleSetNotFoundException.of(9L));

        mockMvc.perform(get("/grading-rule-sets/9")).andExpect(status().isNotFound());
    }

    @Test
    void givenANewSet_whenCreated_thenAnswersCreated() throws Exception {
        when(createUseCase.createGradingRuleSet(any())).thenReturn(detail(5L, GradingRuleSetStatus.DRAFT));

        mockMvc.perform(post("/grading-rule-sets").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nuevo\",\"fromSystemDefault\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void givenABlankName_whenCreated_thenIsRejected() throws Exception {
        mockMvc.perform(post("/grading-rule-sets").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenAValidDraft_whenSaved_thenAnswersTheSet() throws Exception {
        when(saveDraftUseCase.saveGradingRuleSetDraft(any())).thenReturn(detail(5L, GradingRuleSetStatus.DRAFT));

        mockMvc.perform(put("/grading-rule-sets/5/draft").contentType(MediaType.APPLICATION_JSON).content(VALID_DRAFT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(3));
    }

    @Test
    void givenARuleWithoutName_whenTheDraftIsSaved_thenIsRejected() throws Exception {
        String unnamed = VALID_DRAFT.replace("\"name\":\"Parcial desaprobado\"", "\"name\":\"\"");

        mockMvc.perform(put("/grading-rule-sets/5/draft").contentType(MediaType.APPLICATION_JSON).content(unnamed))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenARuleWithoutOutcome_whenTheDraftIsSaved_thenIsRejected() throws Exception {
        String withoutOutcome = VALID_DRAFT.replace("\"outcome\":\"FAILED\",", "");

        mockMvc.perform(put("/grading-rule-sets/5/draft").contentType(MediaType.APPLICATION_JSON).content(withoutOutcome))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenAConditionWithoutThreshold_whenTheDraftIsSaved_thenIsRejected() throws Exception {
        String withoutThreshold = VALID_DRAFT.replace(",\"threshold\":4", "");

        mockMvc.perform(put("/grading-rule-sets/5/draft").contentType(MediaType.APPLICATION_JSON).content(withoutThreshold))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenAnEmptyRuleList_whenTheDraftIsSaved_thenIsRejected() throws Exception {
        mockMvc.perform(put("/grading-rule-sets/5/draft").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Conjunto\",\"revision\":3,\"rules\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenAStaleRevision_whenTheDraftIsSaved_thenAnswersConflictWithTheErrorCode() throws Exception {
        when(saveDraftUseCase.saveGradingRuleSetDraft(any())).thenThrow(GradingRuleSetRevisionMismatchException.of(5L));

        mockMvc.perform(put("/grading-rule-sets/5/draft").contentType(MediaType.APPLICATION_JSON).content(VALID_DRAFT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GRADING_RULE_SET_REVISION_MISMATCH"));
    }

    @Test
    void givenAnInvalidDraft_whenPublished_thenAnswersBadRequestWithTheErrorCode() throws Exception {
        when(publishUseCase.publishGradingRuleSet(5L)).thenThrow(InvalidGradingRuleSetException.missingOtherwiseRule());

        mockMvc.perform(post("/grading-rule-sets/5/publish"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_GRADING_RULE_SET"));
    }

    @Test
    void givenASet_whenCopied_thenAnswersCreated() throws Exception {
        when(copyUseCase.copyGradingRuleSet(5L)).thenReturn(detail(6L, GradingRuleSetStatus.DRAFT));

        mockMvc.perform(post("/grading-rule-sets/5/copy"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(6));
    }

    @Test
    void givenASet_whenRetired_thenAnswersTheRetiredSet() throws Exception {
        when(retireUseCase.retireGradingRuleSet(5L)).thenReturn(detail(5L, GradingRuleSetStatus.RETIRED));

        mockMvc.perform(post("/grading-rule-sets/5/retire"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETIRED"));
    }
}
