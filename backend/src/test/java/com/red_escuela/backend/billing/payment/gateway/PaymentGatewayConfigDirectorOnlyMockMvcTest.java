package com.red_escuela.backend.billing.payment.gateway;

import com.red_escuela.backend.billing.payment.domain.BankCbuFixtures;
import com.red_escuela.backend.billing.payment.domain.PaymentGatewayConfigChange;
import com.red_escuela.backend.billing.payment.repository.PaymentGatewayConfigChangeRepository;
import com.red_escuela.backend.billing.repository.PaymentGatewayConfigRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.storage.QrImageFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.mock.web.MockMultipartFile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PaymentGatewayConfigDirectorOnlyMockMvcTest extends AbstractIntegrationTest {

    private static final String CBU_ONE = BankCbuFixtures.valid(1);
    private static final String CBU_TWO = BankCbuFixtures.valid(2);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private PaymentGatewayConfigRepository configRepository;

    @Autowired
    private PaymentGatewayConfigChangeRepository changeRepository;

    private Person persistPerson(String username) {
        Address address = addressRepository.save(new Address());
        Person person = new Person();
        person.setUsername(username);
        person.setDni(Long.toString(Math.abs((long) (username).hashCode())));
        person.setName("Persona");
        person.setLastname("Prueba");
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        return personRepository.save(person);
    }

    private String bearerOf(String roleName) {
        Person person = persistPerson("config.mockmvc." + roleName.toLowerCase() + "." + System.nanoTime());
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        return "Bearer " + jwtService.generateAccessToken(personRepository.save(person));
    }

    private void putConfig(String token, String body, int expectedStatus) throws Exception {
        mockMvc.perform(put("/payment-config").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void directorCanUpdatePaymentConfig() throws Exception {
        putConfig(bearerOf("DIRECTOR"), "{\"mpEnabled\":true}", 200);

        assertThat(configRepository.findFirstByOrderByIdAsc().orElseThrow().isMpEnabled()).isTrue();
    }

    @Test
    void administrativeCannotUpdatePaymentConfig() throws Exception {
        boolean before = configRepository.findFirstByOrderByIdAsc().orElseThrow().isMpEnabled();

        putConfig(bearerOf("ADMINISTRATIVO"), "{\"mpEnabled\":" + !before + "}", 403);

        assertThat(configRepository.findFirstByOrderByIdAsc().orElseThrow().isMpEnabled()).isEqualTo(before);
        assertThat(changeRepository.findAll()).isEmpty();
    }

    @Test
    void teacherPreceptorAndStudentCannotUpdatePaymentConfig() throws Exception {
        putConfig(bearerOf("DOCENTE"), "{\"mpEnabled\":true}", 403);
        putConfig(bearerOf("PRECEPTOR"), "{\"mpEnabled\":true}", 403);
        putConfig(bearerOf("ALUMNO"), "{\"mpEnabled\":true}", 403);
    }

    @Test
    void administrativeKeepsReadAccessToPaymentConfig() throws Exception {
        mockMvc.perform(get("/payment-config").header("Authorization", bearerOf("ADMINISTRATIVO")))
                .andExpect(status().isOk());
    }

    @Test
    void updateRecordsWhoWhenAndBeforeAndAfterValues() throws Exception {
        String token = bearerOf("DIRECTOR");
        putConfig(token, "{\"mpEnabled\":false,\"bankAlias\":\"alias.uno\",\"bankCbu\":\"" + CBU_ONE + "\",\"accountHolder\":\"Titular Uno\"}", 200);
        putConfig(token, "{\"mpEnabled\":true,\"bankAlias\":\"alias.dos\",\"bankCbu\":\"" + CBU_TWO + "\",\"accountHolder\":\"Titular Dos\"}", 200);

        List<PaymentGatewayConfigChange> changes = changeRepository.findAllByOrderByChangedAtDescIdDesc();
        assertThat(changes).hasSize(2);
        PaymentGatewayConfigChange latest = changes.get(0);
        assertThat(latest.isMpEnabledBefore()).isFalse();
        assertThat(latest.isMpEnabledAfter()).isTrue();
        assertThat(latest.getBankAliasBefore()).isEqualTo("ALIAS.UNO");
        assertThat(latest.getBankAliasAfter()).isEqualTo("ALIAS.DOS");
        assertThat(latest.getBankCbuBefore()).isEqualTo(CBU_ONE);
        assertThat(latest.getBankCbuAfter()).isEqualTo(CBU_TWO);
        assertThat(latest.getAccountHolderBefore()).isEqualTo("Titular Uno");
        assertThat(latest.getAccountHolderAfter()).isEqualTo("Titular Dos");
        assertThat(personRepository.findById(latest.getChangedByPersonId()).orElseThrow().getUsername()).startsWith("config.mockmvc.director.");
        assertThat(latest.getChangedAt()).isEqualTo(configRepository.findFirstByOrderByIdAsc().orElseThrow().getUpdatedAt());
    }

    private void postQr(String token, int expectedStatus) throws Exception {
        MockMultipartFile qr = new MockMultipartFile("qr", "qr.png", "image/png", QrImageFixtures.squarePng(200));
        mockMvc.perform(multipart("/payment-config/qr").file(qr).header("Authorization", token))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void directorCanUploadQr() throws Exception {
        postQr(bearerOf("DIRECTOR"), 200);

        assertThat(configRepository.findFirstByOrderByIdAsc().orElseThrow().getQrImagePath()).isNotNull();
    }

    @Test
    void nonDirectorRolesCannotUploadQr() throws Exception {
        postQr(bearerOf("ADMINISTRATIVO"), 403);
        postQr(bearerOf("DOCENTE"), 403);
        postQr(bearerOf("PRECEPTOR"), 403);
        postQr(bearerOf("ALUMNO"), 403);

        assertThat(changeRepository.findAll()).isEmpty();
    }

    @Test
    void qrUploadRecordsWhoWhenAndPreviousAndNewPath() throws Exception {
        String token = bearerOf("DIRECTOR");
        postQr(token, 200);
        String firstPath = configRepository.findFirstByOrderByIdAsc().orElseThrow().getQrImagePath();
        postQr(token, 200);
        String secondPath = configRepository.findFirstByOrderByIdAsc().orElseThrow().getQrImagePath();

        List<PaymentGatewayConfigChange> changes = changeRepository.findAllByOrderByChangedAtDescIdDesc();
        assertThat(changes).hasSize(2);
        PaymentGatewayConfigChange latest = changes.get(0);
        assertThat(latest.getQrImagePathBefore()).isEqualTo(firstPath);
        assertThat(latest.getQrImagePathAfter()).isEqualTo(secondPath);
        assertThat(latest.getQrImagePathBefore()).isNotEqualTo(latest.getQrImagePathAfter());
        assertThat(personRepository.findById(latest.getChangedByPersonId()).orElseThrow().getUsername()).startsWith("config.mockmvc.director.");
        assertThat(latest.getChangedAt()).isEqualTo(configRepository.findFirstByOrderByIdAsc().orElseThrow().getUpdatedAt());
    }

    @Test
    void updateWithoutDifferencesRecordsNoChange() throws Exception {
        String token = bearerOf("DIRECTOR");
        putConfig(token, "{\"bankAlias\":\"alias.uno\"}", 200);
        putConfig(token, "{\"bankAlias\":\"alias.uno\"}", 200);

        assertThat(changeRepository.findAll()).hasSize(1);
    }

    @Test
    void cbuWithWrongCheckDigitIsRejectedAndNothingIsRecorded() throws Exception {
        String tampered = CBU_ONE.substring(0, 21) + (CBU_ONE.endsWith("0") ? "1" : "0");

        putConfig(bearerOf("DIRECTOR"), "{\"bankCbu\":\"" + tampered + "\"}", 400);

        assertThat(changeRepository.findAll()).isEmpty();
    }

    @Test
    void aliasWithSpaceIsRejected() throws Exception {
        putConfig(bearerOf("DIRECTOR"), "{\"bankAlias\":\"mi alias\"}", 400);
    }

    @Test
    void directorListsChangesNewestFirstWithBeforeAndAfter() throws Exception {
        String token = bearerOf("DIRECTOR");
        putConfig(token, "{\"bankCbu\":\"" + CBU_ONE + "\"}", 200);
        putConfig(token, "{\"bankCbu\":\"" + CBU_TWO + "\"}", 200);

        mockMvc.perform(get("/payment-config/changes").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].bankCbuBefore").value(CBU_ONE))
                .andExpect(jsonPath("$.items[0].bankCbuAfter").value(CBU_TWO));
    }

    @Test
    void changesAreForbiddenWithoutThePaymentGatewayPermission() throws Exception {
        mockMvc.perform(get("/payment-config/changes").header("Authorization", bearerOf("ALUMNO")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/payment-config/changes").header("Authorization", bearerOf("DOCENTE")))
                .andExpect(status().isForbidden());
    }
}
