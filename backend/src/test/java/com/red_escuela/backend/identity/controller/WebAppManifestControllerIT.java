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

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class WebAppManifestControllerIT extends AbstractIntegrationTest {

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

    @BeforeEach
    void cleanBefore() {
        jdbc.update("delete from institution_branding");
    }

    @AfterEach
    void cleanAfter() {
        jdbc.update("delete from institution_branding");
    }

    @Test
    void anonymousVisitorGetsTheManifestWithStaticIconsWhenNoIconIsLoaded() throws Exception {
        mockMvc.perform(get("/institution/manifest.webmanifest"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", startsWith("application/manifest+json")))
                .andExpect(header().string("Cache-Control", startsWith("max-age=300")))
                .andExpect(jsonPath("$.name").value("Agustina Bermejo"))
                .andExpect(jsonPath("$.short_name").value("Agustina B."))
                .andExpect(jsonPath("$.start_url").value("/"))
                .andExpect(jsonPath("$.icons[0].src").value("/icons/icon-192.png"))
                .andExpect(jsonPath("$.icons[1].src").value("/icons/icon-512.png"))
                .andExpect(jsonPath("$.icons[2].src").value("/icons/icon-maskable-512.png"))
                .andExpect(jsonPath("$.icons[2].purpose").value("maskable"));
    }

    @Test
    void manifestPointsToTheBrandedIconOnceTheDirectorUploadsIt() throws Exception {
        String directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistDirector()));
        mockMvc.perform(multipart("/institution/branding/ICON").file(icon()).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/institution/manifest.webmanifest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.icons[0].src").value(startsWith("/api/institution/branding/ICON?size=192&v=")))
                .andExpect(jsonPath("$.icons[1].src").value(startsWith("/api/institution/branding/ICON?size=512&v=")))
                .andExpect(jsonPath("$.icons[2].src").value(startsWith("/api/institution/branding/ICON?size=512&v=")))
                .andExpect(jsonPath("$.icons[2].purpose").value("maskable"));
    }

    private static MockMultipartFile icon() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB), "png", out);
        return new MockMultipartFile("file", "icon.png", "image/png", out.toByteArray());
    }

    private Person persistDirector() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername("manifest.director." + suffix);
        person.setEmail("manifest.director." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName("DIRECTOR").orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
