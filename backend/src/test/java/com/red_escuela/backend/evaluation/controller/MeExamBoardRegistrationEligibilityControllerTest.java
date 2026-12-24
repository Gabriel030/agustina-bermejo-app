package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationEligibilityResponse;
import com.red_escuela.backend.evaluation.usecase.examboard.GetExamBoardRegistrationEligibilityCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.GetExamBoardRegistrationEligibilityUseCase;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.exception.GlobalExceptionHandler;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MeExamBoardRegistrationEligibilityControllerTest {

    private GetExamBoardRegistrationEligibilityUseCase useCase;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        CurrentStudentService currentStudentService = mock(CurrentStudentService.class);
        Student student = new Student();
        student.setId(7L);
        when(currentStudentService.resolveCurrentStudent()).thenReturn(student);
        useCase = mock(GetExamBoardRegistrationEligibilityUseCase.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new MeExamBoardRegistrationEligibilityController(currentStudentService, useCase))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private void decision(DebtBlockDecision decision) {
        when(useCase.get(new GetExamBoardRegistrationEligibilityCommand(7L, 5L, 9L))).thenReturn(ExamBoardRegistrationEligibilityResponse.from(decision));
    }

    @Test
    void blockedStudentGetsDebtReasonWithCountAmountAndReceiptFlag() throws Exception {
        decision(DebtBlockDecision.of(false, 2, Money.of(new BigDecimal("350.50"), Currency.ARS), true));

        mockMvc.perform(get("/me/exam-boards/registration-eligibility").param("examBoardId", "5").param("programSectionEnrollmentId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(false))
                .andExpect(jsonPath("$.blockReason").value("DEBT"))
                .andExpect(jsonPath("$.overdueDocuments").value(2))
                .andExpect(jsonPath("$.overdueAmount.amount").value(350.50))
                .andExpect(jsonPath("$.overdueAmount.currency").value("ARS"))
                .andExpect(jsonPath("$.paymentUnderReview").value(true));
    }

    @Test
    void studentWithoutDebtIsEligibleWithNoWarningFigures() throws Exception {
        decision(DebtBlockDecision.notChecked());

        mockMvc.perform(get("/me/exam-boards/registration-eligibility").param("examBoardId", "5").param("programSectionEnrollmentId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.blockReason").doesNotExist())
                .andExpect(jsonPath("$.overdueDocuments").value(0))
                .andExpect(jsonPath("$.overdueAmount").doesNotExist())
                .andExpect(jsonPath("$.exceptionExpiresAt").doesNotExist())
                .andExpect(jsonPath("$.paymentUnderReview").value(false));
    }

    @Test
    void studentAllowedByExceptionGetsItsExpiry() throws Exception {
        decision(DebtBlockDecision.allowedByException(LocalDateTime.of(2027, 4, 30, 23, 59)));

        mockMvc.perform(get("/me/exam-boards/registration-eligibility").param("examBoardId", "5").param("programSectionEnrollmentId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.exceptionExpiresAt").value("2027-04-30T23:59:00"));
    }

    @Test
    void missingEnrollmentParameterIsABadRequest() throws Exception {
        mockMvc.perform(get("/me/exam-boards/registration-eligibility").param("examBoardId", "5"))
                .andExpect(status().isBadRequest());
    }
}
