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
package de.cadoculus.ocxviewer.views;

import de.cadoculus.ocxviewer.io.OCXParser;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.views.navigator.FxToolkit;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.Header;
import org.ocx_schema.v3x.OcxXMLT;

import java.io.File;
import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeaderPageTest {

    private static final File FILE = new File("data/Endcut/endcuts_v330.3docx");
    private static OcxXMLT ocx;
    private static Object previousFile;

    @BeforeAll
    static void setUp() throws Exception {
        ocx = new OCXParser(FILE).parse().ocx();
        WorkingContext.getInstance().setOcx(ocx);
        previousFile = fileField().get(WorkingContext.getInstance());
        // not setOCXFile: it would overwrite the user's remembered directory
        fileField().set(WorkingContext.getInstance(), FILE);
    }

    @AfterAll
    static void tearDown() throws Exception {
        fileField().set(WorkingContext.getInstance(), previousFile);
    }

    private static Field fileField() throws NoSuchFieldException {
        var field = WorkingContext.class.getDeclaredField("ocxFile");
        field.setAccessible(true);
        return field;
    }

    private static GridPane page(Header header) {
        var original = ocx.getHeader();
        ocx.setHeader(header);
        try {
            return (GridPane) ((ScrollPane) new HeaderPage().getCenter()).getContent();
        } finally {
            ocx.setHeader(original);
        }
    }

    private static List<String> warnings(GridPane grid) {
        return grid.getChildren().stream()
                .filter(atlantafx.base.controls.Message.class::isInstance)
                .map(node -> ((atlantafx.base.controls.Message) node).getDescription())
                .toList();
    }

    private static boolean hasLabel(GridPane grid, String text) {
        return grid.getChildren().stream()
                .anyMatch(node -> node instanceof Label label && text.equals(label.getText()));
    }

    @Test
    void aFileWithoutHeaderStillHasAHeaderPage() {
        FxToolkit.assumeStarted();
        FxToolkit.runAndWait(() -> {
            var grid = page(null);
            assertTrue(hasLabel(grid, "File Name"));
            assertTrue(hasLabel(grid, "Version"));
            assertFalse(hasLabel(grid, "Author"));
            assertEquals(1, warnings(grid).size());
            assertTrue(warnings(grid).getFirst().contains("no Header"));
        });
    }

    @Test
    void anIncompleteHeaderNamesTheMissingAttributes() {
        FxToolkit.assumeStarted();
        var header = new Header();
        header.setAuthor("somebody");
        FxToolkit.runAndWait(() -> {
            var grid = page(header);
            var warning = warnings(grid).getFirst();
            assertTrue(warning.contains("time_stamp") && warning.contains("organization"), warning);
            assertFalse(warning.contains("author"), warning);
            assertTrue(grid.getChildren().stream()
                    .anyMatch(node -> node instanceof TextField field && "somebody".equals(field.getText())));
        });
    }
}
