package com.red_escuela.backend.crm.collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.time.MutableClock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@ActiveProfiles("test")
class CollectionLeavesBillingTablesUntouchedIT extends AbstractOverdueContactIT {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private com.red_escuela.backend.crm.collection.usecase.FlagBrokenPaymentPromisesUseCase flagUseCase;

    private Map<String, Object> snapshot() {
        List<String> tables = jdbc.queryForList("""
                select table_name from information_schema.tables
                where table_schema = 'public' and table_type = 'BASE TABLE'
                  and table_name not in ('collection_case', 'payment_promise', 'person_contact_note', 'person_follow_up_task',
                                         'audit_log', 'flyway_schema_history', 'shedlock')
                  and table_name not like 'audit%' and table_name not like 'outbox%'
                order by table_name""", String.class);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        for (String table : tables) {
            result.put(table, jdbc.queryForObject("select coalesce(md5(string_agg(t::text, ',' order by t::text)), '') from "
                    + table + " t", String.class));
        }
        return result;
    }

    @Test
    void usingEveryCollectionOperationLeavesTheRestOfTheDatabaseUntouched() throws Exception {
        Student student = newStudent();
        installmentDueOn(newCourseEnrollment(student), MARCH_ELEVENTH);
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(MARCH_TWENTY_FIFTH, LocalTime.of(10, 0)));
        Person staff = newPerson("billing-staff", "DIRECTOR");
        String token = "Bearer " + jwtService.generateAccessToken(staff);
        Map<String, Object> before = snapshot();

        mockMvc.perform(post("/collection-cases/" + student.getId() + "/take").header("Authorization", token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/collection-cases/" + student.getId() + "/contacts").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"CALL\",\"note\":\"Promete pagar\",\"promise\":{\"promisedDate\":\"2027-03-26\","
                        + "\"promisedAmount\":{\"amount\":\"1000.00\",\"currency\":\"ARS\"}}}")).andExpect(status().isCreated());
        mockMvc.perform(get("/collection-cases?size=100").header("Authorization", token)).andExpect(status().isOk());
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2027, 3, 29, 10, 0));
        flagUseCase.flagBrokenPaymentPromises();

        assertThat(snapshot()).isEqualTo(before);
    }
}
