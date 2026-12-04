package com.ega.curriculum;

import com.ega.identity.EgaPrincipal;
import com.ega.identity.LearnerSettingsService;
import java.net.URI;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/curriculum")
class CurriculumController {

    private final CurriculumQueries queries;
    private final LearnerSettingsService learners;
    private final Clock clock;

    CurriculumController(CurriculumQueries queries, LearnerSettingsService learners, Clock clock) {
        this.queries = queries;
        this.learners = learners;
        this.clock = clock;
    }

    @GetMapping
    ResponseEntity<?> curriculum(@AuthenticationPrincipal EgaPrincipal principal) {
        var settings = learners.forUser(principal.userId());
        var today = CurriculumDay.of(clock, settings.zone(), settings.curriculumStartDate());
        return queries.active(today).<ResponseEntity<?>>map(ResponseEntity::ok).orElseGet(() -> {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                    "No curriculum has been imported yet.");
            problem.setType(URI.create("urn:ega:curriculum-missing"));
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
        });
    }
}
