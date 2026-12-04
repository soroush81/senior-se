package com.ega.curriculum;

import java.util.Map;

/**
 * A lesson as read from curriculum/lessons/&lt;ref&gt;.md.
 *
 * @param ref  path under lessons/ without ".md", e.g. m01/w01/d01-jvm-architecture
 * @param meta front matter
 * @param body Markdown after the front matter
 * @param code code files listed in the front matter: path relative to the lesson directory → content
 */
record LessonFile(String ref, SyllabusModel.LessonMeta meta, String body, Map<String, String> code) {
}
