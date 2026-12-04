package com.ega.identity;

import java.net.URI;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
class MeController {

    record MeResponse(UUID id, String email, String displayName, String role, boolean mustChangePassword,
                      Preferences preferences) {
    }

    /** PATCH semantics: null = unchanged. */
    record UpdateMeRequest(
            @Size(min = 1, max = 80) String displayName,
            @Size(max = 64) String timezone,
            @Pattern(regexp = "fa|en") String locale,
            @Pattern(regexp = "jalali|gregorian") String calendar,
            @Pattern(regexp = "auto|light|dark") String theme,
            LocalDate curriculumStartDate,
            @Min(15) @Max(240) Integer dailyMinutes) {
    }

    record ChangePasswordRequest(@NotBlank @Size(max = 1024) String currentPassword,
                                 @NotBlank @Size(max = 1024) String newPassword) {
        @Override
        public String toString() {
            return "ChangePasswordRequest[***]";
        }
    }

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuditLog audit;

    MeController(UserRepository users, PasswordEncoder encoder, AuditLog audit) {
        this.users = users;
        this.encoder = encoder;
        this.audit = audit;
    }

    @GetMapping
    MeResponse me(@AuthenticationPrincipal EgaPrincipal principal) {
        UserAccount account = users.findById(principal.userId()).orElseThrow();
        return new MeResponse(account.publicId(), account.email(), account.displayName(), account.role().name(),
                account.mustChangePassword(), users.preferences(account.id()));
    }

    @PatchMapping
    @Transactional
    MeResponse update(@AuthenticationPrincipal EgaPrincipal principal, @Valid @RequestBody UpdateMeRequest body,
                      HttpServletRequest request) {
        long id = principal.userId();
        Preferences old = users.preferences(id);
        if (body.timezone() != null) {
            try {
                ZoneId.of(body.timezone());
            } catch (DateTimeException e) {
                throw badRequest("Unknown timezone: " + body.timezone());
            }
        }
        Preferences updated = new Preferences(
                coalesce(body.timezone(), old.timezone()),
                coalesce(body.locale(), old.locale()),
                coalesce(body.calendar(), old.calendar()),
                coalesce(body.theme(), old.theme()),
                coalesce(body.curriculumStartDate(), old.curriculumStartDate()),
                body.dailyMinutes() != null ? body.dailyMinutes() : old.dailyMinutes());
        List<String> changed = new ArrayList<>();
        if (!updated.equals(old)) {
            users.updatePreferences(id, updated);
            diff(old, updated, changed);
        }
        if (body.displayName() != null && !body.displayName().isBlank()) {
            users.updateDisplayName(id, body.displayName().strip());
            changed.add("displayName");
        }
        if (!changed.isEmpty()) {
            audit.record(id, "PROFILE_UPDATED", request, Map.of("fields", changed));
        }
        return me(principal);
    }

    @PostMapping("/password")
    @Transactional
    ResponseEntity<Void> changePassword(@AuthenticationPrincipal EgaPrincipal principal,
                                        @Valid @RequestBody ChangePasswordRequest body, HttpServletRequest request) {
        UserAccount account = users.findById(principal.userId()).orElseThrow();
        if (!encoder.matches(body.currentPassword(), account.passwordHash())) {
            audit.record(account.id(), "PASSWORD_CHANGE_FAILED", request, null);
            throw badRequest("Current password is incorrect.");
        }
        if (!PasswordPolicy.isAcceptable(body.newPassword())) {
            throw badRequest("Password must be " + PasswordPolicy.MIN_LENGTH + "–" + PasswordPolicy.MAX_LENGTH
                    + " characters.");
        }
        if (body.newPassword().equals(body.currentPassword())) {
            throw badRequest("New password must differ from the current one.");
        }
        users.updatePassword(account.id(), encoder.encode(body.newPassword()));
        audit.record(account.id(), "PASSWORD_CHANGED", request, null);
        return ResponseEntity.noContent().build();
    }

    private static void diff(Preferences a, Preferences b, List<String> out) {
        if (!a.timezone().equals(b.timezone())) out.add("timezone");
        if (!a.locale().equals(b.locale())) out.add("locale");
        if (!a.calendar().equals(b.calendar())) out.add("calendar");
        if (!a.theme().equals(b.theme())) out.add("theme");
        if (!java.util.Objects.equals(a.curriculumStartDate(), b.curriculumStartDate())) out.add("curriculumStartDate");
        if (a.dailyMinutes() != b.dailyMinutes()) out.add("dailyMinutes");
    }

    private static <T> T coalesce(T value, T fallback) {
        return value != null ? value : fallback;
    }

    private static ErrorResponseException badRequest(String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setType(URI.create("urn:ega:validation"));
        return new ErrorResponseException(HttpStatus.BAD_REQUEST, problem, null);
    }
}
