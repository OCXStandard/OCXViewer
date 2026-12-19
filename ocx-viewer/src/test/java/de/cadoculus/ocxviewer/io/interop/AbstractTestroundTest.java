/*
 * Copyright 2026 Carsten Zerbst
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cadoculus.ocxviewer.io.interop;

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.io.SchemaValidationIssue;
import de.cadoculus.ocxviewer.io.SchemaValidator;
import de.cadoculus.ocxviewer.logging.LoggerHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Base class for the regression tests using the files of one test round of the OCX Interoperability Forum,
 * found below {@code data/OCXInteroperabilityForum}. For every {@code .3docx} file of the round
 * <ul>
 *     <li>loading with the {@link OCXParser} must work without error and detect the round's schema version</li>
 *     <li>validation against the XSD of the schema version declared by the file's namespace (as preselected in the schema check) must report no errors</li>
 * </ul>
 * Each file results in its own dynamic test, so a failing file does not hide the others.
 * The tests run headless (no JavaFX window open).
 * <p>
 * Because of their runtime the tests are tagged {@value #TAG} and only run on request: {@code mvn test -Pinterop}.
 * </p>
 */
@Tag(AbstractTestroundTest.TAG)
abstract class AbstractTestroundTest {

    /** The JUnit tag of the interoperability forum tests, excluded from the default test run */
    static final String TAG = "interop";

    /** The root folder of the interoperability forum test data, relative to the project root */
    static final Path FORUM_DATA = Path.of("data", "OCXInteroperabilityForum");

    @BeforeAll
    static void setUpLogging() {
        LoggerHelper.initLogging(new File("data/testLog4j2.xml"));
    }

    /**
     * @return the folder name of the test round below {@link #FORUM_DATA}, e.g. "Testround1"
     */
    abstract String testround();

    /**
     * @return the schema version used by the files of the test round
     */
    abstract OCXSchemaVersion expectedVersion();

    @TestFactory
    Stream<DynamicTest> loadFiles() throws IOException {
        return ocxFiles().stream().map(file -> DynamicTest.dynamicTest("load " + name(file), file.toUri(), () -> {
            var result = new OCXParser(file.toFile()).parse();

            assertNotNull(result.ocx(), "no OCX document read from " + file);
            assertNotNull(result.ocx().getForm(), "no vessel read from " + file);
            assertTrue(result.versionDetected(), "schema version of " + file + " was not detected, namespace " + result.originalNamespace());
            assertEquals(expectedVersion(), result.schemaVersion(), "unexpected schema version for " + file);
        }));
    }

    @TestFactory
    Stream<DynamicTest> validateFiles() throws IOException {
        return ocxFiles().stream().map(file -> DynamicTest.dynamicTest("validate " + name(file), file.toUri(), () -> {
            // validate against the schema version the schema check dialogue preselects: the one of the file's namespace
            var namespace = SchemaValidator.detectNamespace(file.toFile());
            var version = OCXSchemaVersion.fromNamespace(namespace).orElse(null);
            assertNotNull(version, "no OCX version known for namespace " + namespace + " of " + file);

            List<SchemaValidationIssue> issues = new SchemaValidator(file.toFile(), version).validate();
            var errors = issues.stream()
                    .filter(i -> i.severity() != SchemaValidationIssue.Severity.WARNING)
                    .toList();
            assertTrue(errors.isEmpty(), () -> errors.size() + " schema errors validating " + file + " against OCX "
                    + version.getDisplayName() + ":\n" + errors.stream().limit(10).map(Object::toString)
                    .collect(Collectors.joining("\n")));
        }));
    }

    /**
     * @return all OCX files of the test round, sorted by path; fails if the round contains no files
     */
    List<Path> ocxFiles() throws IOException {
        var dir = FORUM_DATA.resolve(testround());
        assertTrue(Files.isDirectory(dir), "missing test data folder " + dir.toAbsolutePath());
        try (var paths = Files.walk(dir)) {
            var files = paths.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".3docx"))
                    .sorted()
                    .toList();
            assertFalse(files.isEmpty(), "no .3docx files below " + dir.toAbsolutePath());
            return files;
        }
    }

    private String name(Path file) {
        return FORUM_DATA.resolve(testround()).relativize(file).toString();
    }
}
