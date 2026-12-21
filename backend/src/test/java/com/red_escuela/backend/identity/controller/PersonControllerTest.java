package com.red_escuela.backend.identity.controller;

import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.dto.UpdateOwnProfileRequest;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PersonControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private Person persistPersonWithRole(String username, String dni, String roleName) {
        Address address = new Address();
        entityManager.persist(address);

        Person person = new Person();
        person.setName("Nombre");
        person.setLastname("Apellido");
        person.setUsername(username);
        person.setDni(dni);
        person.setEmail(username + "@example.com");
        person.setPassword(passwordEncoder.encode("Correcta123"));
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);

        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);

        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    @Test
    void putMeUpdatesOnlyOwnPersonAndNeverTheDni() throws Exception {
        Person propio = persistPersonWithRole("propio1", "60111222", "ALUMNO");
        Person otro = persistPersonWithRole("otro1", "60333444", "ALUMNO");
        String token = jwtService.generateAccessToken(propio);

        UpdateOwnProfileRequest request = new UpdateOwnProfileRequest(
                "nuevo.email@example.com", "1155556666", null, null, null, "Calle Nueva", "10", null, "Ciudad", null, null, null, "Correcta123");

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("propio1@example.com"))
                .andExpect(jsonPath("$.telefono").value("1155556666"));

        entityManager.flush();
        entityManager.clear();
        Person propioActualizado = personRepository.findById(propio.getId()).orElseThrow();
        assertThat(propioActualizado.emailValue()).isEqualTo("propio1@example.com");
        assertThat(propioActualizado.getPhoneNumber()).isEqualTo("1155556666");
        assertThat(propioActualizado.getDni()).isEqualTo("60111222");

        Person otroSinCambios = personRepository.findById(otro.getId()).orElseThrow();
        assertThat(otroSinCambios.emailValue()).isEqualTo("otro1@example.com");
        assertThat(otroSinCambios.getPhoneNumber()).isNull();
    }

    @Test
    void putMeActualizaElDniPropio() throws Exception {
        Person propio = persistPersonWithRole("propio3", "60777888", "ALUMNO");
        String token = jwtService.generateAccessToken(propio);

        UpdateOwnProfileRequest request = new UpdateOwnProfileRequest(
                null, null, null, "60999000", null, null, null, null, null, null, null, null, "Correcta123");

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dni").value("60999000"));

        entityManager.flush();
        entityManager.clear();
        Person propioActualizado = personRepository.findById(propio.getId()).orElseThrow();
        assertThat(propioActualizado.getDni()).isEqualTo("60999000");
    }

    @Test
    void putMeWithOversizedFieldsReturns400() throws Exception {
        Person propio = persistPersonWithRole("propio6", "60555666", "ALUMNO");
        String token = jwtService.generateAccessToken(propio);
        String tooLong = "x".repeat(201);

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content("{\"street\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putMeWithExistingDniReturns400() throws Exception {
        persistPersonWithRole("propio4", "60111333", "ALUMNO");
        Person propio = persistPersonWithRole("propio5", "60222444", "ALUMNO");
        String token = jwtService.generateAccessToken(propio);

        UpdateOwnProfileRequest request = new UpdateOwnProfileRequest(
                null, null, null, "60111333", null, null, null, null, null, null, null, null, "Correcta123");

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putMeWithExistingEmailReportsEmailConflictAndNotDniConflict() throws Exception {
        persistPersonWithRole("emailowner", "60111444", "ALUMNO");
        Person propio = persistPersonWithRole("emailrequester", "60222555", "ALUMNO");
        String token = jwtService.generateAccessToken(propio);

        UpdateOwnProfileRequest request = new UpdateOwnProfileRequest(
                "emailowner@example.com", null, null, null, null, null, null, null, null, null, null, null, "Correcta123");

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void putMeWithBlankDniKeepsTheCurrentDni() throws Exception {
        Person propio = persistPersonWithRole("blankdni", "60333666", "ALUMNO");
        String token = jwtService.generateAccessToken(propio);

        UpdateOwnProfileRequest request = new UpdateOwnProfileRequest(
                null, null, null, "   ", null, null, null, null, null, null, null, null);

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dni").value("60333666"));

        entityManager.flush();
        entityManager.clear();
        assertThat(personRepository.findById(propio.getId()).orElseThrow().getDni()).isEqualTo("60333666");
    }

    @Test
    void getMeReturnsOwnProfileWithRoles() throws Exception {
        Person propio = persistPersonWithRole("propio2", "60555666", "PRECEPTOR");
        String token = jwtService.generateAccessToken(propio);

        mockMvc.perform(get("/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(propio.getId()))
                .andExpect(jsonPath("$.nombre").value("Nombre"))
                .andExpect(jsonPath("$.roles[0]").value("PRECEPTOR"));
    }

    @Test
    void getMeWithoutAuthReturns401OrForbidden() throws Exception {
        mockMvc.perform(get("/me"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void putMeWithoutAuthReturns401OrForbidden() throws Exception {
        UpdateOwnProfileRequest request = new UpdateOwnProfileRequest(
                "x@example.com", null, null, null, null, null, null, null, null, null, null, null);

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void rejectedAvatarUploadKeepsThePreviousPhoto() throws Exception {
        Person owner = persistPersonWithRole("avatar1", "60121212", "ALUMNO");
        String token = jwtService.generateAccessToken(owner);
        java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.io.ByteArrayOutputStream encoded = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(picture, "png", encoded);
        byte[] previousPhoto = encoded.toByteArray();

        mockMvc.perform(multipart("/me/avatar")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", previousPhoto))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(multipart("/me/avatar")
                        .file(new MockMultipartFile("file", "foto.gif", "image/gif", new byte[] {9, 9}))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));

        mockMvc.perform(get("/me/avatar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().bytes(previousPhoto));
    }

    @Test
    void removingTheAvatarLeavesThePersonWithoutPhotoAndIsIdempotent() throws Exception {
        Person owner = persistPersonWithRole("avatar5", "60161616", "ALUMNO");
        String token = jwtService.generateAccessToken(owner);
        java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.io.ByteArrayOutputStream encoded = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(picture, "png", encoded);
        mockMvc.perform(multipart("/me/avatar")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", encoded.toByteArray()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/me/avatar").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/me/avatar").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/me/avatar").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void avatarWithOnlyTheMagicBytesIsRejectedAsInvalidImage() throws Exception {
        Person owner = persistPersonWithRole("avatar4", "60151515", "ALUMNO");
        String token = jwtService.generateAccessToken(owner);
        byte[] fake = new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};

        mockMvc.perform(multipart("/me/avatar")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", fake))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_IMAGE"));
    }

    @Test
    void avatarUploadWithoutDeclaredContentTypeIsRejectedAsUnsupportedFileTypeInsteadOfFailing() throws Exception {
        Person owner = persistPersonWithRole("avatar3", "60141414", "ALUMNO");
        String token = jwtService.generateAccessToken(owner);

        mockMvc.perform(multipart("/me/avatar")
                        .file(new MockMultipartFile("file", "foto.png", null, new byte[] {1, 2}))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));
    }

    @Test
    void getAvatarReturns404WhenTheStoredFileIsMissing() throws Exception {
        Person owner = persistPersonWithRole("avatar2", "60131313", "ALUMNO");
        owner.setAvatarPath("avatars/missing-" + owner.getId() + ".png");
        entityManager.flush();
        String token = jwtService.generateAccessToken(owner);

        mockMvc.perform(get("/me/avatar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    private void putMeDocument(String token, String documentType, String number, org.springframework.test.web.servlet.ResultMatcher status, String code) throws Exception {
        var body = objectMapper.createObjectNode();
        if (documentType != null) {
            body.put("documentType", documentType);
        }
        body.put("dni", number);
        body.put("currentPassword", "Correcta123");
        var result = mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status);
        if (code != null) {
            result.andExpect(jsonPath("$.code").value(code));
        }
    }

    @Test
    @org.junit.jupiter.api.Tag("D-233")
    void putMeAcceptsAPassportAndReturnsItsType() throws Exception {
        Person own = persistPersonWithRole("passportowner", "60555001", "ALUMNO");
        String token = jwtService.generateAccessToken(own);

        mockMvc.perform(put("/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content("{\"documentType\":\"PASSPORT\",\"dni\":\"ab123456\",\"currentPassword\":\"Correcta123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentType").value("PASSPORT"))
                .andExpect(jsonPath("$.dni").value("AB123456"));
    }

    @Test
    @org.junit.jupiter.api.Tag("D-233")
    void putMeRejectsADniWithLettersAndAPassportWithSymbols() throws Exception {
        Person own = persistPersonWithRole("badformat", "60555002", "ALUMNO");
        String token = jwtService.generateAccessToken(own);

        putMeDocument(token, "DNI", "1234567A", status().isBadRequest(), "INVALID_DOCUMENT_NUMBER");
        putMeDocument(token, null, "12.345.678", status().isBadRequest(), "INVALID_DOCUMENT_NUMBER");
        putMeDocument(token, "PASSPORT", "AB-123", status().isBadRequest(), "INVALID_DOCUMENT_NUMBER");
    }

    @Test
    @org.junit.jupiter.api.Tag("D-233")
    void uniquenessIsByTypeAndNumber() throws Exception {
        persistPersonWithRole("holder", "60555003", "ALUMNO");
        Person own = persistPersonWithRole("sameNumber", "60555004", "ALUMNO");
        String token = jwtService.generateAccessToken(own);

        putMeDocument(token, "DNI", "60555003", status().isBadRequest(), "DNI_ALREADY_EXISTS");
        putMeDocument(token, "OTHER", "60555003", status().isOk(), null);
    }
}
