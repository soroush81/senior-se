package com.ega.curriculum;

import java.util.List;

/** Parsed curriculum plus the SHA-256 of every file it was read from (in manifest order). */
record LoadedCurriculum(SyllabusModel.Manifest manifest, List<SyllabusModel.Month> months,
                        List<SyllabusModel.Topic> topics, String checksum) {
}
