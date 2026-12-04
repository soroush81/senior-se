package com.ega.curriculum;

import java.util.List;

/** Invalid curriculum content or an import that would break versioning rules. */
public class CurriculumException extends RuntimeException {

    private final List<String> problems;

    public CurriculumException(List<String> problems) {
        super(String.join("; ", problems.size() > 20 ? problems.subList(0, 20) : problems)
                + (problems.size() > 20 ? " … (" + problems.size() + " problems)" : ""));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}
