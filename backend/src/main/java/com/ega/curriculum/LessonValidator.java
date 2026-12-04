package com.ega.curriculum;

import com.ega.curriculum.SyllabusModel.ContentStatus;
import com.ega.curriculum.SyllabusModel.LessonMeta;
import com.ega.curriculum.SyllabusModel.Reference;
import com.ega.curriculum.SyllabusModel.Session;
import com.ega.curriculum.SyllabusModel.SessionKind;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rules for one lesson file (LESSON_FORMAT.md). Machine-checkable quality gates only; facts are checked by
 * reading the cited sources when the lesson is written, and recorded in the front matter's statusNote.
 */
final class LessonValidator {

    /** The 13 lesson parts (spec CU-3), numbered 1..13 as "## N." with Persian digits; 0 (review) and 14 (journal) optional. */
    static final int FIRST_PART = 1;
    static final int LAST_PART = 13;
    static final int REFERENCES_PART = 12;
    private static final Pattern HEADING = Pattern.compile("^## ([۰-۹]+)\\.", Pattern.MULTILINE);
    private static final Pattern URL = Pattern.compile("https?://[^\\s)>\\]\"'`]+");
    private static final Pattern CODE_LINK = Pattern.compile("\\]\\((code/[^)\\s]+)\\)");
    private static final Pattern MERMAID = Pattern.compile("^```mermaid\\R(.*?)^```", Pattern.MULTILINE | Pattern.DOTALL);
    private static final Pattern ID = Pattern.compile("m\\d{2}-w\\d{2}-d\\d{2}");
    private static final Set<String> MERMAID_TYPES = Set.of("flowchart", "graph", "sequenceDiagram", "classDiagram",
            "stateDiagram", "stateDiagram-v2", "erDiagram", "gantt", "pie", "mindmap", "timeline", "C4Context",
            "C4Container", "C4Component", "C4Dynamic", "quadrantChart", "xychart-beta", "block-beta");

    private LessonValidator() {
    }

    static void validate(LessonFile lesson, Session session, Set<String> knownTopics, Set<String> allowedHosts,
                         List<String> errors) {
        String where = "lesson " + lesson.ref();
        LessonMeta m = lesson.meta();
        String expectedId = lesson.ref().substring(0, 11).replace('/', '-');
        if (m.id() == null || !ID.matcher(m.id()).matches() || !m.id().equals(expectedId)) {
            errors.add(where + ": id must be " + expectedId + ", was " + m.id());
        }
        if (m.title() == null || m.title().isBlank()) {
            errors.add(where + ": title is required");
        }
        if (m.kind() != session.kind()) {
            errors.add(where + ": kind " + m.kind() + " differs from the session kind " + session.kind());
        }
        if (m.status() == null || m.status() == ContentStatus.SYLLABUS) {
            errors.add(where + ": status must be DRAFT, VALIDATED or REVIEWED");
        }
        if (m.status() != null && m.status() != ContentStatus.DRAFT && (m.statusNote() == null || m.statusNote().isBlank())) {
            errors.add(where + ": statusNote must say how the lesson was validated");
        }
        if (m.difficulty() < 1 || m.difficulty() > 5) {
            errors.add(where + ": difficulty must be 1..5");
        }
        if (m.minutes() < 15 || m.minutes() > 240) {
            errors.add(where + ": minutes must be 15..240");
        }
        for (String t : m.topicsOrEmpty()) {
            if (!knownTopics.contains(t)) {
                errors.add(where + ": unknown topic " + t);
            }
        }
        if (!new HashSet<>(m.topicsOrEmpty()).equals(new HashSet<>(session.topicsOrEmpty()))) {
            errors.add(where + ": topics " + m.topicsOrEmpty() + " differ from the session's " + session.topicsOrEmpty());
        }
        if (!lesson.body().stripLeading().startsWith("# ")) {
            errors.add(where + ": body must start with a '# ' title");
        }

        // References: allowlisted hosts; every URL in the body is a declared reference and vice versa.
        Set<String> declared = new LinkedHashSet<>();
        for (Reference r : m.referencesOrEmpty()) {
            if (r.url() == null || r.title() == null || r.title().isBlank()) {
                errors.add(where + ": every reference needs a title and a url");
                continue;
            }
            declared.add(r.url());
            String host = host(r.url());
            if (host == null || !r.url().startsWith("https://")) {
                errors.add(where + ": reference must be an https URL: " + r.url());
            } else if (!allowedHosts.contains(host)) {
                errors.add(where + ": reference host not in sources.yaml: " + host);
            }
        }
        Set<String> inBody = urls(lesson.body());
        for (String u : inBody) {
            if (!declared.contains(u)) {
                errors.add(where + ": URL in the text is not a declared reference: " + u);
            }
        }
        for (String u : declared) {
            if (!inBody.contains(u)) {
                errors.add(where + ": declared reference is not cited in the text: " + u);
            }
        }

        // Code: links in the text and files in the front matter must match.
        Set<String> linked = new LinkedHashSet<>();
        Matcher cl = CODE_LINK.matcher(lesson.body());
        while (cl.find()) {
            linked.add(cl.group(1));
        }
        Set<String> listed = new LinkedHashSet<>(m.codeOrEmpty());
        for (String c : linked) {
            if (!listed.contains(c)) {
                errors.add(where + ": linked code file is not listed in front matter: " + c);
            }
        }
        for (String c : listed) {
            if (!linked.contains(c)) {
                errors.add(where + ": listed code file is never linked in the text: " + c);
            }
            if (!c.endsWith(".java")) {
                errors.add(where + ": code files must be .java (compiled in CI): " + c);
            }
        }

        Matcher mm = MERMAID.matcher(lesson.body());
        while (mm.find()) {
            String first = mm.group(1).strip().split("\\s+", 2)[0];
            if (!MERMAID_TYPES.contains(first)) {
                errors.add(where + ": unknown Mermaid diagram type '" + first + "'");
            }
        }

        if (session.kind() == SessionKind.CORE) {
            validateCoreStructure(lesson, m, where, errors);
        }
    }

    private static void validateCoreStructure(LessonFile lesson, LessonMeta m, String where, List<String> errors) {
        List<Integer> numbers = new ArrayList<>();
        Matcher h = HEADING.matcher(lesson.body());
        while (h.find()) {
            numbers.add(persianToInt(h.group(1)));
        }
        List<Integer> parts = numbers.stream().filter(n -> n >= FIRST_PART && n <= LAST_PART).toList();
        List<Integer> expected = java.util.stream.IntStream.rangeClosed(FIRST_PART, LAST_PART).boxed().toList();
        if (!parts.equals(expected)) {
            errors.add(where + ": CORE lessons need sections ## ۱. .. ## ۱۳. once each, in order; found " + numbers);
        }
        if (m.status() != ContentStatus.DRAFT && m.referencesOrEmpty().size() < 2) {
            errors.add(where + ": a validated CORE lesson needs at least 2 references");
        }
        String refs = section(lesson.body(), REFERENCES_PART);
        if (refs != null) {
            for (Reference r : m.referencesOrEmpty()) {
                if (r.url() != null && !refs.contains(r.url())) {
                    errors.add(where + ": reference missing from section ۱۲: " + r.url());
                }
            }
        }
    }

    /** Text of "## N." up to the next "## " heading, or null. */
    static String section(String body, int number) {
        Matcher h = HEADING.matcher(body);
        while (h.find()) {
            if (persianToInt(h.group(1)) == number) {
                int start = h.end();
                int next = body.indexOf("\n## ", start);
                return body.substring(start, next < 0 ? body.length() : next);
            }
        }
        return null;
    }

    static Set<String> urls(String text) {
        Set<String> out = new LinkedHashSet<>();
        Matcher u = URL.matcher(text);
        while (u.find()) {
            String url = u.group();
            while (url.endsWith(".") || url.endsWith(",") || url.endsWith("،") || url.endsWith(";")) {
                url = url.substring(0, url.length() - 1);
            }
            out.add(url);
        }
        return out;
    }

    private static String host(String url) {
        try {
            return URI.create(url).getHost();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static int persianToInt(String digits) {
        int n = 0;
        for (char c : digits.toCharArray()) {
            n = n * 10 + (c - '۰');
        }
        return n;
    }
}
