package com.ega.curriculum;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parsed curriculum plus the SHA-256 of every file it was read from (in manifest order).
 *
 * @param lessons  lesson files referenced by sessions, by ref
 * @param problems files that were referenced but could not be read (reported by the validator)
 */
record LoadedCurriculum(SyllabusModel.Manifest manifest, List<SyllabusModel.Month> months,
                        List<SyllabusModel.Topic> topics, Set<String> sourceHosts,
                        Map<String, LessonFile> lessons, List<String> problems, String checksum) {
}
