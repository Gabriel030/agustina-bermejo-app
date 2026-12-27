package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.exception.StudentListSortInvalidException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentSortTest {

    @Test
    void blankSortOrdersByLastnameAscending() {
        Sort sort = StudentSort.parse(null).toSort();

        assertThat(sort.getOrderFor("person.lastname").isAscending()).isTrue();
        assertThat(sort.getOrderFor("person.name").isAscending()).isTrue();
    }

    @Test
    void legajoDescendingOrdersByFileDescendingWithIdAsTieBreaker() {
        Sort sort = StudentSort.parse("legajo,desc").toSort();

        assertThat(sort.getOrderFor("person.file").isDescending()).isTrue();
        assertThat(sort.getOrderFor("id").isAscending()).isTrue();
    }

    @Test
    void lastnameWithoutDirectionIsAscending() {
        assertThat(StudentSort.parse("lastname").descending()).isFalse();
    }

    @Test
    void unknownColumnIsRejected() {
        assertThatThrownBy(() -> StudentSort.parse("dni,asc")).isInstanceOf(StudentListSortInvalidException.class);
    }

    @Test
    void unknownDirectionIsRejected() {
        assertThatThrownBy(() -> StudentSort.parse("legajo,up")).isInstanceOf(StudentListSortInvalidException.class);
    }

    @Test
    void extraPartsAreRejected() {
        assertThatThrownBy(() -> StudentSort.parse("legajo,asc,x")).isInstanceOf(StudentListSortInvalidException.class);
    }
}
