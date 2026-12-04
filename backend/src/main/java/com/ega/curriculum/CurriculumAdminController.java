package com.ega.curriculum;

import com.ega.identity.AuditLog;
import com.ega.identity.EgaPrincipal;
import java.net.URI;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only (see SecurityConfig): re-import the syllabus from the configured directory. */
@RestController
@RequestMapping("/api/v1/admin/curriculum")
class CurriculumAdminController {

    private final CurriculumImporter importer;
    private final CurriculumProperties props;
    private final AuditLog audit;

    CurriculumAdminController(CurriculumImporter importer, CurriculumProperties props, AuditLog audit) {
        this.importer = importer;
        this.props = props;
        this.audit = audit;
    }

    @PostMapping("/import")
    CurriculumImporter.Result importNow(@AuthenticationPrincipal EgaPrincipal principal, HttpServletRequest request) {
        var result = importer.importFrom(props.path());
        audit.record(principal.userId(), "CURRICULUM_IMPORT", request,
                Map.of("version", result.version(), "outcome", result.outcome().name()));
        return result;
    }

    @ExceptionHandler(CurriculumException.class)
    ProblemDetail invalid(CurriculumException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                "Curriculum is invalid or its version was not bumped.");
        problem.setType(URI.create("urn:ega:curriculum-invalid"));
        problem.setProperty("problems", e.problems());
        return problem;
    }
}
