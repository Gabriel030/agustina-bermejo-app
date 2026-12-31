package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.EnrollmentSummaryResponse;
import com.red_escuela.backend.academicrecord.dto.PeopleSearchAccessResponse;
import com.red_escuela.backend.academicrecord.dto.PeopleSearchGroupResponse;
import com.red_escuela.backend.academicrecord.dto.PeopleSearchResponse;
import com.red_escuela.backend.academicrecord.dto.ProspectSearchItemResponse;
import com.red_escuela.backend.academicrecord.dto.StaffSearchItemResponse;
import com.red_escuela.backend.academicrecord.dto.StudentSearchItemResponse;
import com.red_escuela.backend.enrollment.api.StudentEnrollmentSummary;
import com.red_escuela.backend.enrollment.api.StudentEnrollmentSummaryReader;
import com.red_escuela.backend.identity.api.StaffSearchPage;
import com.red_escuela.backend.identity.api.StaffSearchReader;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.StudentOnboardingSummary;
import com.red_escuela.backend.identity.api.StudentSearchHit;
import com.red_escuela.backend.identity.api.StudentSearchPage;
import com.red_escuela.backend.identity.api.StudentSearchReader;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class PeopleSearchReader {

    public static final int GROUP_LIMIT = 8;

    private final StudentSearchReader studentSearchReader;
    private final StudentEnrollmentSummaryReader enrollmentSummaryReader;
    private final StudentFinder studentFinder;
    private final StaffSearchReader staffSearchReader;

    public PeopleSearchReader(StudentSearchReader studentSearchReader, StudentEnrollmentSummaryReader enrollmentSummaryReader,
                              StudentFinder studentFinder, StaffSearchReader staffSearchReader) {
        this.studentSearchReader = studentSearchReader;
        this.enrollmentSummaryReader = enrollmentSummaryReader;
        this.studentFinder = studentFinder;
        this.staffSearchReader = staffSearchReader;
    }

    public PeopleSearchResponse search(String query, PeopleSearchAccessResponse access) {
        return new PeopleSearchResponse(
                access.students() ? students(query) : null,
                access.prospects() ? prospects(query) : null,
                access.staff() ? staff(query) : null);
    }

    private PeopleSearchGroupResponse<StudentSearchItemResponse> students(String query) {
        StudentSearchPage page = studentSearchReader.search(query, GROUP_LIMIT);
        Map<Long, List<StudentEnrollmentSummary>> enrollments = enrollmentSummaryReader.byStudent(
                page.items().stream().map(StudentSearchHit::id).toList());
        List<StudentSearchItemResponse> items = page.items().stream()
                .map(hit -> new StudentSearchItemResponse(hit.id(), hit.firstName(), hit.lastName(), hit.dni(), hit.file(),
                        hit.withdrawn(), enrollments.getOrDefault(hit.id(), List.of()).stream()
                        .map(summary -> new EnrollmentSummaryResponse(summary.kind(), summary.name(), summary.status()))
                        .toList()))
                .toList();
        return new PeopleSearchGroupResponse<>(items, page.total());
    }

    private PeopleSearchGroupResponse<ProspectSearchItemResponse> prospects(String query) {
        PageResponse<StudentOnboardingSummary> page = studentFinder.listProspectsPage(query, 0, GROUP_LIMIT);
        return new PeopleSearchGroupResponse<>(page.items().stream()
                .map(prospect -> new ProspectSearchItemResponse(prospect.studentId(), prospect.firstName(), prospect.lastName(), prospect.email()))
                .toList(), page.totalElements());
    }

    private PeopleSearchGroupResponse<StaffSearchItemResponse> staff(String query) {
        StaffSearchPage page = staffSearchReader.search(query, GROUP_LIMIT);
        return new PeopleSearchGroupResponse<>(page.items().stream()
                .map(hit -> new StaffSearchItemResponse(hit.id(), hit.firstName(), hit.lastName(), hit.roles()))
                .toList(), page.total());
    }
}
