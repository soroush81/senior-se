package com.ega.curriculum;

import com.ega.curriculum.SyllabusModel.Month;
import com.ega.curriculum.SyllabusModel.Session;
import com.ega.curriculum.SyllabusModel.SessionKind;
import com.ega.curriculum.SyllabusModel.Topic;
import com.ega.curriculum.SyllabusModel.Week;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Structural rules for the syllabus. Returns every problem found (not just the first) so a content
 * author can fix them in one pass.
 */
final class CurriculumValidator {

    static final Set<String> DOMAINS =
            Set.of("JAVA", "SPRING", "CS", "DB", "ARCH", "DIST", "SD", "INFRA", "PERF", "SEC", "LEAD");
    private static final Pattern VERSION = Pattern.compile("\\d{4}\\.\\d{1,2}\\.\\d{1,3}");
    private static final Pattern SLUG = Pattern.compile("[a-z]+\\.[a-z0-9-]+");
    private static final Pattern LESSON_REF = Pattern.compile("m\\d{2}/w\\d{2}/d\\d{2}-[a-z0-9-]+");
    private static final Set<SessionKind> WEEKDAY_KINDS = EnumSet.of(SessionKind.CORE, SessionKind.PROJECT, SessionKind.EXAM);
    private static final Set<SessionKind> DAY6_KINDS = EnumSet.of(SessionKind.LAB, SessionKind.EXAM);
    private static final Set<SessionKind> DAY7_KINDS = EnumSet.of(SessionKind.REVIEW, SessionKind.EXAM);

    private CurriculumValidator() {
    }

    /** @param lessonsDir where lesson files live (curriculum/lessons); lesson refs must exist as .md there */
    static List<String> validate(LoadedCurriculum c, Path lessonsDir) {
        List<String> errors = new ArrayList<>();
        var manifest = c.manifest();
        if (manifest.version() == null || !VERSION.matcher(manifest.version()).matches()) {
            errors.add("curriculum.yaml: version must look like YYYY.M.N, was " + manifest.version());
        }
        if (manifest.weeks() != 52 || manifest.daysPerWeek() != 7) {
            errors.add("curriculum.yaml: expected 52 weeks × 7 days");
        }

        Map<String, Topic> topics = new HashMap<>();
        for (Topic t : c.topics()) {
            if (t.slug() == null || !SLUG.matcher(t.slug()).matches()) {
                errors.add("topics: invalid slug " + t.slug());
                continue;
            }
            if (topics.put(t.slug(), t) != null) {
                errors.add("topics: duplicate slug " + t.slug());
            }
            if (!DOMAINS.contains(t.domain())) {
                errors.add("topics: " + t.slug() + " has unknown domain " + t.domain());
            }
            if (t.level() < 1 || t.level() > 5) {
                errors.add("topics: " + t.slug() + " level must be 1..5");
            }
            if (t.title() == null || t.title().isBlank()) {
                errors.add("topics: " + t.slug() + " has no title");
            }
        }
        for (Topic t : c.topics()) {
            for (String r : t.requiresOrEmpty()) {
                if (!topics.containsKey(r)) {
                    errors.add("topics: " + t.slug() + " requires unknown topic " + r);
                }
            }
        }
        findCycle(topics).ifPresent(cycle -> errors.add("topics: prerequisite cycle " + cycle));

        int expectedWeek = 1;
        int expectedMonth = 1;
        for (Month m : c.months()) {
            String where = "month " + m.month();
            if (m.month() != expectedMonth++) {
                errors.add(where + ": months must be 1..12 in order");
            }
            if (isBlank(m.slug()) || isBlank(m.title()) || isBlank(m.titleFa())) {
                errors.add(where + ": slug, title and titleFa are required");
            }
            if (m.difficulty() < 1 || m.difficulty() > 5) {
                errors.add(where + ": difficulty must be 1..5");
            }
            if (m.targets() != null) {
                m.targets().forEach((domain, level) -> {
                    if (!DOMAINS.contains(domain) || level < 0 || level > 5) {
                        errors.add(where + ": invalid target " + domain + "=" + level);
                    }
                });
            }
            if (m.weeks() == null || m.weeks().isEmpty()) {
                errors.add(where + ": no weeks");
                continue;
            }
            for (Week w : m.weeks()) {
                String wk = "week " + w.week();
                if (w.week() != expectedWeek) {
                    errors.add(wk + ": expected week " + expectedWeek + " (weeks must be contiguous)");
                }
                expectedWeek = w.week() + 1;
                if (isBlank(w.theme())) {
                    errors.add(wk + ": theme is required");
                }
                if (w.sessions() == null || w.sessions().size() != 7) {
                    errors.add(wk + ": must have exactly 7 sessions");
                    continue;
                }
                for (int i = 0; i < 7; i++) {
                    validateSession(w.sessions().get(i), i + 1, wk, topics, lessonsDir, errors);
                }
            }
        }
        if (c.months().size() != 12) {
            errors.add("expected 12 months, found " + c.months().size());
        }
        if (expectedWeek != 53) {
            errors.add("expected weeks 1..52, last week was " + (expectedWeek - 1));
        }
        return errors;
    }

    private static void validateSession(Session s, int expectedDay, String wk, Map<String, Topic> topics,
                                        Path lessonsDir, List<String> errors) {
        String where = wk + " day " + expectedDay;
        if (s.day() != expectedDay) {
            errors.add(where + ": day must be " + expectedDay + ", was " + s.day());
        }
        if (s.kind() == null) {
            errors.add(where + ": kind is required");
        } else {
            Set<SessionKind> allowed = expectedDay <= 5 ? WEEKDAY_KINDS : expectedDay == 6 ? DAY6_KINDS : DAY7_KINDS;
            if (!allowed.contains(s.kind())) {
                errors.add(where + ": kind " + s.kind() + " not allowed (allowed: " + allowed + ")");
            }
        }
        if (isBlank(s.title())) {
            errors.add(where + ": title is required");
        }
        Set<String> seen = new HashSet<>();
        for (String t : s.topicsOrEmpty()) {
            if (!topics.containsKey(t)) {
                errors.add(where + ": unknown topic " + t);
            }
            if (!seen.add(t)) {
                errors.add(where + ": duplicate topic " + t);
            }
        }
        if (s.kind() == SessionKind.CORE && s.topicsOrEmpty().isEmpty()) {
            errors.add(where + ": CORE sessions need at least one topic");
        }
        if (s.estMinutes() != null && (s.estMinutes() < 15 || s.estMinutes() > 240)) {
            errors.add(where + ": estMinutes must be 15..240");
        }
        if (s.difficulty() != null && (s.difficulty() < 1 || s.difficulty() > 5)) {
            errors.add(where + ": difficulty must be 1..5");
        }
        if (s.lesson() != null) {
            if (!LESSON_REF.matcher(s.lesson()).matches()) {
                errors.add(where + ": lesson ref must look like m01/w01/d01-slug, was " + s.lesson());
            } else if (lessonsDir != null && !Files.isRegularFile(lessonsDir.resolve(s.lesson() + ".md"))) {
                errors.add(where + ": lesson file not found: " + s.lesson() + ".md");
            }
        } else if (s.statusOrDefault() != SyllabusModel.ContentStatus.SYLLABUS) {
            errors.add(where + ": contentStatus " + s.statusOrDefault() + " needs a lesson ref");
        }
    }

    /** Depth-first search for a cycle in the prerequisite graph; returns it as "a -> b -> a". */
    private static java.util.Optional<String> findCycle(Map<String, Topic> topics) {
        Map<String, Integer> state = new HashMap<>(); // 1 = on stack, 2 = done
        for (String start : topics.keySet()) {
            List<String> path = new ArrayList<>();
            String cycle = dfs(start, topics, state, path);
            if (cycle != null) {
                return java.util.Optional.of(cycle);
            }
        }
        return java.util.Optional.empty();
    }

    private static String dfs(String slug, Map<String, Topic> topics, Map<String, Integer> state, List<String> path) {
        Integer s = state.get(slug);
        if (s != null && s == 2) {
            return null;
        }
        if (s != null && s == 1) {
            int from = path.indexOf(slug);
            List<String> cycle = new ArrayList<>(path.subList(from, path.size()));
            cycle.add(slug);
            return String.join(" -> ", cycle);
        }
        state.put(slug, 1);
        path.add(slug);
        Topic t = topics.get(slug);
        if (t != null) {
            for (String r : t.requiresOrEmpty()) {
                if (topics.containsKey(r)) {
                    String cycle = dfs(r, topics, state, path);
                    if (cycle != null) {
                        return cycle;
                    }
                }
            }
        }
        path.remove(path.size() - 1);
        state.put(slug, 2);
        return null;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
