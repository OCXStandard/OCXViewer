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
package de.cadoculus.ocxviewer.utils;

import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuidHelperTest {

    private static final String UUID = "3f2504e0-4f89-11d3-9a0c-0305e82c3301";
    private static final String NO_UUID = "{3F2504E0-4F89-11D3-9A0C-0305E82C3301}";

    @Test
    void missingGuidIsAccepted() {
        for (var version : OCXSchemaVersion.values()) {
            assertTrue(GuidHelper.validate(version, null).isEmpty(), version.getDisplayName());
        }
    }

    @Test
    void uuidIsRequiredFrom320() {
        assertTrue(GuidHelper.validate(OCXSchemaVersion.V320, UUID).isEmpty());
        assertTrue(GuidHelper.validate(OCXSchemaVersion.V330, UUID.toUpperCase()).isEmpty());
        assertFalse(GuidHelper.validate(OCXSchemaVersion.V320, NO_UUID).isEmpty());
        assertFalse(GuidHelper.validate(OCXSchemaVersion.V330, "GUID-1").isEmpty());
        assertFalse(GuidHelper.validate(OCXSchemaVersion.V320, "").isEmpty());
    }

    @Test
    void anyShortStringIsValidUntil310() {
        assertTrue(GuidHelper.validate(OCXSchemaVersion.V300, NO_UUID).isEmpty());
        assertTrue(GuidHelper.validate(OCXSchemaVersion.V310, "GUID-1").isEmpty());
        assertFalse(GuidHelper.validate(OCXSchemaVersion.V310, "").isEmpty());
        assertFalse(GuidHelper.validate(OCXSchemaVersion.V300, "x".repeat(41)).isEmpty());
        assertFalse(GuidHelper.validate(OCXSchemaVersion.V310, "a\tb").isEmpty());
    }
}
