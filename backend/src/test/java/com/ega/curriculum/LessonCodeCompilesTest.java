package com.ega.curriculum;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Every Java file shipped with a lesson must compile (compiled only, never run). */
class LessonCodeCompilesTest {

    static final Path LESSONS = Path.of("../curriculum/lessons");

    @TestFactory
    Stream<DynamicTest> lessonCodeCompiles() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(LESSONS)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        assertThat(files).isNotEmpty();
        return files.stream().map(f -> DynamicTest.dynamicTest(LESSONS.relativize(f).toString(), () -> compile(f)));
    }

    private static void compile(Path file) throws Exception {
        Path out = Files.createTempDirectory("lesson-code");
        String jmh = Path.of(org.openjdk.jmh.annotations.Benchmark.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).toString();
        StringWriter diagnostics = new StringWriter();
        boolean ok = ToolProvider.getSystemJavaCompiler()
                .getTask(diagnostics, null, null,
                        List.of("-proc:none", "-Xlint:none", "-classpath", jmh, "-d", out.toString()),
                        null,
                        ToolProvider.getSystemJavaCompiler().getStandardFileManager(null, null, null)
                                .getJavaFileObjects(file))
                .call();
        assertThat(ok).as(diagnostics.toString()).isTrue();
    }
}
