package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class InstitutionBrandingControllerIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private String directorToken;
    private String docenteToken;

    @BeforeEach
    void createUsers() {
        jdbc.update("delete from institution_branding");
        directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DIRECTOR")));
        docenteToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DOCENTE")));
    }

    @AfterEach
    void clean() {
        jdbc.update("delete from institution_branding");
    }

    @Test
    void directorUploadsALogoAndAnonymousVisitorsCanReadItAndTheSummary() throws Exception {
        mockMvc.perform(multipart("/institution/branding/LIGHT").file(file("logo.png", png(600, 150))).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/institution/branding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.light").value(true))
                .andExpect(jsonPath("$.dark").value(false))
                .andExpect(jsonPath("$.icon").value(false));
        mockMvc.perform(get("/institution/branding/LIGHT"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));
    }

    @Test
    void theIconIsServedResizedForThePwaManifest() throws Exception {
        mockMvc.perform(multipart("/institution/branding/ICON").file(file("icon.png", png(512, 512))).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isNoContent());

        byte[] small = mockMvc.perform(get("/institution/branding/ICON").param("size", "192")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();

        BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(small));
        assertThat(image.getWidth()).isEqualTo(192);
    }

    @Test
    void anInvalidImageIsRejectedAndNothingIsStored() throws Exception {
        mockMvc.perform(multipart("/institution/branding/ICON").file(file("icon.png", png(300, 200))).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from institution_branding", Long.class)).isZero();
    }

    @Test
    void onlyTheDirectorCanChangeTheBranding() throws Exception {
        mockMvc.perform(multipart("/institution/branding/LIGHT").file(file("logo.png", png(600, 150))).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + docenteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/institution/branding/LIGHT").header("Authorization", "Bearer " + docenteToken)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/institution/branding/LIGHT")).andExpect(status().isUnauthorized());
    }

    @Test
    void removingALogoMakesItDisappearAndReadingItNotFound() throws Exception {
        mockMvc.perform(multipart("/institution/branding/DARK").file(file("logo.png", png(600, 150))).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/institution/branding/DARK").header("Authorization", "Bearer " + directorToken)).andExpect(status().isNoContent());

        mockMvc.perform(get("/institution/branding/DARK")).andExpect(status().isNotFound());
    }

    private static MockMultipartFile file(String name, byte[] bytes) {
        return new MockMultipartFile("file", name, "image/png", bytes);
    }

    private static byte[] png(int width, int height) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", out);
        return out.toByteArray();
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername("branding." + roleName.toLowerCase() + "." + suffix);
        person.setEmail("branding." + roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
