package com.red_escuela.backend.academicstructure.controller;

import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OfferingImageIT extends AbstractIntegrationTest {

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
    private IssuingScenarioFactory factory;

    @Test
    void directorUploadsAndRemovesAProgramImageThatIsServedWithoutSession() throws Exception {
        String token = tokenWithRole("DIRECTOR");
        Long programId = factory.newProgram(Currency.ARS, 80000, 50000).programId();

        mockMvc.perform(multipart("/programs/{id}/image", programId).file(image(640, 360))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        String body = mockMvc.perform(get("/programs/{id}", programId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String imageUrl = objectMapper.readTree(body).path("imageUrl").asText();
        assertThat(imageUrl).startsWith("/public/offering-images/");

        mockMvc.perform(get(imageUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));

        mockMvc.perform(delete("/programs/{id}/image", programId).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/programs/{id}", programId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.imageUrl").doesNotExist());
    }

    @Test
    void imageSmallerThanTheMinimumIsRejected() throws Exception {
        Long programId = factory.newProgram(Currency.ARS, 80000, 50000).programId();

        mockMvc.perform(multipart("/programs/{id}/image", programId).file(image(100, 100))
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header("Authorization", "Bearer " + tokenWithRole("DIRECTOR")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCannotChangeAProgramImage() throws Exception {
        Long programId = factory.newProgram(Currency.ARS, 80000, 50000).programId();

        mockMvc.perform(delete("/programs/{id}/image", programId)
                        .header("Authorization", "Bearer " + tokenWithRole("ALUMNO")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownImageNameIsNotFound() throws Exception {
        mockMvc.perform(get("/public/offering-images/{name}", "not-an-image.jpg"))
                .andExpect(status().isNotFound());
    }

    private static MockMultipartFile image(int width, int height) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", bytes);
        return new MockMultipartFile("file", "cover.jpg", "image/jpeg", bytes.toByteArray());
    }

    private String tokenWithRole(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String username = roleName.toLowerCase() + "." + System.nanoTime();
        person.setUsername(username);
        person.setDni(Long.toString(Math.abs((long) username.hashCode())));
        person.setName("Persona");
        person.setLastname("Prueba");
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }
}
