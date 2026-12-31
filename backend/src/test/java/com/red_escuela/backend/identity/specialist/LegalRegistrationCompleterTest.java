package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RegisterRequest;
import com.red_escuela.backend.identity.exception.GuardianEmailSameAsStudentException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegalRegistrationCompleterTest {

    @Mock
    private LegalMinorChecker legalMinorChecker;
    @InjectMocks
    private LegalRegistrationCompleter completer;

    @BeforeEach
    void treatTheApplicantAsMinor() {
        when(legalMinorChecker.isMinor(any(LocalDate.class))).thenReturn(true);
    }

    private static final String STUDENT = "ana@example.com";

    private static RegisterRequest request(String guardianEmail) {
        RegisterRequest request = mock(RegisterRequest.class);
        when(request.acceptedTerms()).thenReturn(true);
        when(request.acceptedPrivacy()).thenReturn(true);
        when(request.acceptedInstitutionalNotices()).thenReturn(true);
        when(request.birthDate()).thenReturn(LocalDate.of(2012, 1, 1));
        when(request.guardianName()).thenReturn("Marta Perez");
        when(request.guardianRelationship()).thenReturn("Madre");
        when(request.guardianEmail()).thenReturn(guardianEmail);
        return request;
    }

    @ParameterizedTest
    @ValueSource(strings = {"ana@example.com", " ANA@Example.com ", "ana+guardian@example.com"})
    void minorCannotUseTheirOwnMailboxAsGuardian(String guardianEmail) {
        RegisterRequest request = request(guardianEmail);

        assertThatThrownBy(() -> completer.requireValid(request, STUDENT))
                .isInstanceOf(GuardianEmailSameAsStudentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"marta@example.com", "ana@example.org"})
    void minorCanRegisterWithADifferentGuardianMailbox(String guardianEmail) {
        RegisterRequest request = request(guardianEmail);

        assertThatCode(() -> completer.requireValid(request, STUDENT)).doesNotThrowAnyException();
    }
}
