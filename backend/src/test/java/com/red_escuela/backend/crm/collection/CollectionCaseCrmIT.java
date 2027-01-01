package com.red_escuela.backend.crm.collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.shared.time.MutableClock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class CollectionCaseCrmIT extends AbstractOverdueContactIT {

    private static final String CASES = "/collection-cases";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private ObjectMapper objectMapper;

    private String token(String role) {
        Person person = newPerson(role.toLowerCase(), role);
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private String tokenOf(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private void today(LocalDate date) {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(date, LocalTime.of(10, 0)));
    }

    private Student overdueStudent() {
        Student student = newStudent();
        installmentDueOn(newCourseEnrollment(student), MARCH_ELEVENTH);
        today(MARCH_TWENTY_FIFTH);
        return student;
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request, String token,
                               String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode created(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private String contactBody(String promiseDate, String amount) {
        String promise = promiseDate == null ? "null" : "{\"promisedDate\":\"" + promiseDate + "\",\"promisedAmount\":"
                + (amount == null ? "null" : "{\"amount\":\"" + amount + "\",\"currency\":\"ARS\"}") + "}";
        return "{\"type\":\"CALL\",\"note\":\"Se comprometió a pagar\",\"promise\":" + promise + "}";
    }

    private List<Long> studentIds(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("items").forEach(item -> ids.add(item.get("studentId").asLong()));
        return ids;
    }

    @Test
    void theCollectionListHasTheSameStudentsAsTheOverdueContactList() throws Exception {
        Student first = overdueStudent();
        Student second = overdueStudent();
        String administrative = token("ADMINISTRATIVO");

        JsonNode base = json(send(get("/collection-reminders/contact-list?size=100"), administrative, null));
        JsonNode crm = json(send(get(CASES + "?size=100"), administrative, null));

        assertThat(studentIds(crm)).containsExactlyInAnyOrderElementsOf(studentIds(base)).contains(first.getId(), second.getId());
    }

    @Test
    void theListShowsDaysOverdueTheResponsibleAndTheNextTask() throws Exception {
        Student student = overdueStudent();
        String administrative = token("ADMINISTRATIVO");
        String row = "$.items[?(@.studentId==" + student.getId() + ")]";

        send(get(CASES + "?size=100"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath(row + ".oldestDaysOverdue").value(contains(14)))
                .andExpect(jsonPath(row + ".promiseState").value(contains("NONE")))
                .andExpect(jsonPath(row + ".assigneePersonId").value(contains((Object) null)))
                .andExpect(jsonPath(row + ".nextTaskDueDate").value(contains((Object) null)));
        send(post(CASES + "/" + student.getId() + "/take"), administrative, null).andExpect(status().isOk());
        send(post(CASES + "/" + student.getId() + "/tasks"), administrative,
                "{\"description\":\"Llamar al alumno\",\"dueDate\":\"2027-03-26\"}").andExpect(status().isCreated());

        send(get(CASES + "?size=100"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath(row + ".assigneeName").value(contains("Persona Contacto administrativo")))
                .andExpect(jsonPath(row + ".nextTaskDueDate").value(contains("2027-03-26")))
                .andExpect(jsonPath(row + ".nextTaskDescription").value(contains("Llamar al alumno")));
    }

    @Test
    void theListFiltersByPromiseStateAndAssigneeOnTheServer() throws Exception {
        Student taken = overdueStudent();
        Student untouched = overdueStudent();
        String administrative = token("ADMINISTRATIVO");
        send(post(CASES + "/" + taken.getId() + "/take"), administrative, null).andExpect(status().isOk());

        JsonNode unassigned = json(send(get(CASES + "?size=100&unassigned=true"), administrative, null));
        JsonNode withPromise = json(send(get(CASES + "?size=100&promises=PENDING"), administrative, null));

        assertThat(studentIds(unassigned)).contains(untouched.getId()).doesNotContain(taken.getId());
        assertThat(studentIds(withPromise)).doesNotContain(taken.getId(), untouched.getId());
    }

    @Test
    void facetsCountEveryValueAndIgnoreTheOwnColumnFilter() throws Exception {
        Student taken = overdueStudent();
        overdueStudent();
        String administrative = token("ADMINISTRATIVO");
        send(post(CASES + "/" + taken.getId() + "/take"), administrative, null).andExpect(status().isOk());

        JsonNode facets = json(send(get(CASES + "/facets?unassigned=true"), administrative, null));

        assertThat(facets.get("assignees").size()).isGreaterThanOrEqualTo(2);
        assertThat(facets.get("promises")).hasSize(4);
        assertThat(facets.get("lastContact")).hasSize(4);
        assertThat(facets.get("nextTask")).hasSize(4);
        long namedAssignees = 0;
        for (JsonNode assignee : facets.get("assignees")) {
            if (!assignee.get("personId").isNull()) {
                namedAssignees += assignee.get("count").asLong();
            }
        }
        assertThat(namedAssignees).isGreaterThanOrEqualTo(1);
    }

    @Test
    void theListAndFacetsRequireTheOverdueContactsPermission() throws Exception {
        overdueStudent();
        for (String role : List.of("PRECEPTOR", "DOCENTE", "ALUMNO")) {
            send(get(CASES), token(role), null).andExpect(status().isForbidden());
            send(get(CASES + "/facets"), token(role), null).andExpect(status().isForbidden());
        }
        mockMvc.perform(get(CASES)).andExpect(status().isUnauthorized());
    }

    @Test
    void anUnknownSortColumnIsRejected() throws Exception {
        send(get(CASES + "?sort=balance,asc"), token("ADMINISTRATIVO"), null).andExpect(status().isBadRequest());
    }

    @Test
    void takingACaseTwiceIsRejectedAndOnlyTheDirectorCanReassign() throws Exception {
        Student student = overdueStudent();
        Person director = newPerson("director", "DIRECTOR");
        Person preceptor = newPerson("preceptor", "PRECEPTOR");
        String administrative = token("ADMINISTRATIVO");

        JsonNode taken = json(send(post(CASES + "/" + student.getId() + "/take"), administrative, null));
        send(post(CASES + "/" + student.getId() + "/take"), token("PRECEPTOR"), null).andExpect(status().isConflict());
        String reassign = "{\"assigneePersonId\":" + preceptor.getId() + ",\"version\":" + taken.get("version").asLong() + "}";
        send(put(CASES + "/" + student.getId() + "/assignee"), administrative, reassign).andExpect(status().isForbidden());
        JsonNode reassigned = json(send(put(CASES + "/" + student.getId() + "/assignee"), tokenOf(director), reassign));

        assertThat(reassigned.get("assigneePersonId").asLong()).isEqualTo(preceptor.getId());
        send(put(CASES + "/" + student.getId() + "/assignee"), tokenOf(director), reassign).andExpect(status().isConflict());
    }

    @Test
    void theCaseResponsibleFollowsTheAssignableAsOwnerTraitOfTheRole() throws Exception {
        Student student = overdueStudent();
        Person director = newPerson("director", "DIRECTOR");
        Person teacher = newPerson("docente", "DOCENTE");
        Person subdirector = newPerson("subdirector", "SUBDIRECTOR");
        JsonNode taken = json(send(post(CASES + "/" + student.getId() + "/take"), tokenOf(director), null));
        String assignee = CASES + "/" + student.getId() + "/assignee";
        String body = "{\"assigneePersonId\":%d,\"version\":" + taken.get("version").asLong() + "}";
        setAssignableAsOwner("DOCENTE", true);
        setAssignableAsOwner("SUBDIRECTOR", false);
        try {
            send(put(assignee), tokenOf(director), body.formatted(subdirector.getId())).andExpect(status().isUnprocessableEntity());
            JsonNode reassigned = json(send(put(assignee), tokenOf(director), body.formatted(teacher.getId())));

            assertThat(reassigned.get("assigneePersonId").asLong()).isEqualTo(teacher.getId());
        } finally {
            setAssignableAsOwner("DOCENTE", false);
            setAssignableAsOwner("SUBDIRECTOR", true);
        }
    }

    private void setAssignableAsOwner(String roleName, boolean assignable) {
        jdbc.update("update role set assignable_as_owner = ? where name = ?", assignable, roleName);
    }

    @Test
    void aStudentCannotBeTheResponsibleOfACase() throws Exception {
        Student student = overdueStudent();
        Student other = newStudent();
        Person director = newPerson("director", "DIRECTOR");
        JsonNode taken = json(send(post(CASES + "/" + student.getId() + "/take"), tokenOf(director), null));

        send(put(CASES + "/" + student.getId() + "/assignee"), tokenOf(director), "{\"assigneePersonId\":"
                + other.getPerson().getId() + ",\"version\":" + taken.get("version").asLong() + "}")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aContactWithAPromiseAppearsInTheHistoryAsPending() throws Exception {
        Student student = overdueStudent();
        String administrative = token("ADMINISTRATIVO");

        JsonNode contact = created(send(post(CASES + "/" + student.getId() + "/contacts"), administrative,
                contactBody("2027-03-31", "50000.00")));

        assertThat(contact.get("promise").get("status").asString()).isEqualTo("PENDING");
        assertThat(contact.get("promise").get("promisedAmount").get("amount").asString()).isEqualTo("50000.00");
        send(get(CASES + "/" + student.getId() + "/contacts"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].note").value("Se comprometió a pagar"))
                .andExpect(jsonPath("$.items[0].promise.promisedDate").value("2027-03-31"));
        send(get(CASES + "/" + student.getId() + "/promises"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].status").value("PENDING"));
        send(get(CASES + "/" + student.getId()), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.promiseState").value("PENDING"));
    }

    @Test
    void aPromiseWithAPastDateOrANonPositiveAmountIsRejected() throws Exception {
        Student student = overdueStudent();
        String administrative = token("ADMINISTRATIVO");

        send(post(CASES + "/" + student.getId() + "/contacts"), administrative, contactBody("2027-03-24", null))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PAYMENT_PROMISE_DATE_IN_PAST"));
        send(post(CASES + "/" + student.getId() + "/contacts"), administrative, contactBody("2027-03-31", "0.00"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PAYMENT_PROMISE_AMOUNT_INVALID"));
        send(get(CASES + "/" + student.getId() + "/contacts"), administrative, null).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void anExpiredPromiseWithoutPaymentBecomesBrokenAndCreatesATaskForTheResponsible() throws Exception {
        Student student = overdueStudent();
        Person administrativePerson = newPerson("administrativo", "ADMINISTRATIVO");
        String administrative = tokenOf(administrativePerson);
        send(post(CASES + "/" + student.getId() + "/take"), administrative, null).andExpect(status().isOk());
        send(post(CASES + "/" + student.getId() + "/contacts"), administrative, contactBody("2027-03-26", "50000.00"))
                .andExpect(status().isCreated());
        today(LocalDate.of(2027, 3, 29));

        assertThat(flagBrokenPromises()).isGreaterThanOrEqualTo(1);
        send(get(CASES + "/" + student.getId() + "/promises"), administrative, null)
                .andExpect(jsonPath("$.items[0].status").value("BROKEN"));
        send(get(CASES + "/" + student.getId() + "/tasks"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].assigneePersonId").value(administrativePerson.getId()))
                .andExpect(jsonPath("$.items[0].status").value("OPEN"));
        assertThat(flagBrokenPromises()).isZero();
        send(get(CASES + "/" + student.getId() + "/tasks"), administrative, null).andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void aPaymentThatCoversThePromiseMakesItFulfilledAndNoTaskIsCreated() throws Exception {
        Student student = newStudent();
        var invoice = installmentDueOn(newCourseEnrollment(student), MARCH_ELEVENTH);
        today(MARCH_TWENTY_FIFTH);
        String administrative = token("ADMINISTRATIVO");
        send(post(CASES + "/" + student.getId() + "/contacts"), administrative, contactBody("2027-03-28", "100000.00"))
                .andExpect(status().isCreated());
        com.red_escuela.backend.billing.support.BillingTestFixtures.registerApprovedGatewayPayment(invoice.getId(),
                com.red_escuela.backend.shared.domain.TestMoney.ars(100000));
        today(LocalDate.of(2027, 3, 30));

        send(get(CASES + "/" + student.getId() + "/promises"), administrative, null)
                .andExpect(jsonPath("$.items[0].status").value("FULFILLED"));
        flagBrokenPromises();
        assertThat(flagBrokenPromises()).isZero();
        send(get(CASES + "/" + student.getId() + "/tasks"), administrative, null).andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void aPaymentBelowThePromisedAmountLeavesThePromiseBroken() throws Exception {
        Student student = newStudent();
        var invoice = installmentDueOn(newCourseEnrollment(student), MARCH_ELEVENTH);
        today(MARCH_TWENTY_FIFTH);
        String administrative = token("ADMINISTRATIVO");
        send(post(CASES + "/" + student.getId() + "/contacts"), administrative, contactBody("2027-03-28", "100000.00"))
                .andExpect(status().isCreated());
        com.red_escuela.backend.billing.support.BillingTestFixtures.registerApprovedGatewayPayment(invoice.getId(),
                com.red_escuela.backend.shared.domain.TestMoney.ars(40000));
        today(LocalDate.of(2027, 3, 30));

        send(get(CASES + "/" + student.getId() + "/promises"), administrative, null)
                .andExpect(jsonPath("$.items[0].status").value("BROKEN"));
    }

    @Test
    void tasksCanBeCreatedAndCompletedAndOverdueOnesAreMarked() throws Exception {
        Student student = overdueStudent();
        String administrative = token("ADMINISTRATIVO");

        JsonNode task = created(send(post(CASES + "/" + student.getId() + "/tasks"), administrative,
                "{\"description\":\"Pedir comprobante\",\"dueDate\":\"2027-03-20\"}"));

        assertThat(task.get("overdue").asBoolean()).isTrue();
        json(send(post(CASES + "/" + student.getId() + "/tasks/" + task.get("id").asLong() + "/complete"), administrative, null));
        send(get(CASES + "/" + student.getId() + "/tasks"), administrative, null)
                .andExpect(jsonPath("$.items[0].status").value("DONE")).andExpect(jsonPath("$.items[0].overdue").value(false));
        send(post(CASES + "/" + student.getId() + "/tasks/999999999/complete"), administrative, null).andExpect(status().isNotFound());
    }

    @Test
    void studentsAndTeachersNeverReachNotesPromisesOrTasks() throws Exception {
        Student student = overdueStudent();
        send(post(CASES + "/" + student.getId() + "/contacts"), token("ADMINISTRATIVO"), contactBody("2027-03-31", null))
                .andExpect(status().isCreated());
        Person self = student.getPerson();
        String own = tokenOf(self);
        for (String suffix : List.of("", "/contacts", "/promises", "/tasks")) {
            send(get(CASES + "/" + student.getId() + suffix), own, null).andExpect(status().isForbidden());
            send(get(CASES + "/" + student.getId() + suffix), token("DOCENTE"), null).andExpect(status().isForbidden());
        }
        send(post(CASES + "/" + student.getId() + "/contacts"), own, contactBody(null, null)).andExpect(status().isForbidden());
    }

    @Test
    void listingsArePaginatedAndTheSizeIsCapped() throws Exception {
        Student student = overdueStudent();
        String administrative = token("ADMINISTRATIVO");
        for (int index = 0; index < 3; index++) {
            send(post(CASES + "/" + student.getId() + "/contacts"), administrative, contactBody(null, null)).andExpect(status().isCreated());
        }

        send(get(CASES + "/" + student.getId() + "/contacts?page=0&size=2"), administrative, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2))).andExpect(jsonPath("$.totalElements").value(3));
        send(get(CASES + "/" + student.getId() + "/contacts?page=0&size=100000"), administrative, null)
                .andExpect(jsonPath("$.size").value(100));
        send(get(CASES + "?page=0&size=1"), administrative, null).andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    void anUnknownStudentIsNotFound() throws Exception {
        send(get(CASES + "/987654321"), token("ADMINISTRATIVO"), null).andExpect(status().isNotFound());
    }

    @Autowired private com.red_escuela.backend.crm.collection.usecase.FlagBrokenPaymentPromisesUseCase flagUseCase;

    private int flagBrokenPromises() {
        return flagUseCase.flagBrokenPaymentPromises();
    }
}
