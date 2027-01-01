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

import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.io.SchemaValidator;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The penetration test data. */
class PenetrationTestDataTest {

    private static final File DATA = new File("data/Penetration/penetrations_v330.3docx");

    @Test
    void testDataPassesTheSchemaCheck() throws Exception {
        assertEquals(List.of(), new SchemaValidator(DATA, OCXSchemaVersion.V330).validate());
    }
}
