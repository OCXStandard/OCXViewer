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

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Check the format of GUIDRef values against the rules of the OCX schema version of the loaded file.
 * <ul>
 *     <li>3.0.0 - 3.1.0: the simple type guid is a normalizedString (no tab, carriage return or line feed)
 *     with a length of 1 to 40 characters</li>
 *     <li>from 3.2.0: the simple type guid must be a UUID, e.g. 3f2504e0-4f89-11d3-9a0c-0305e82c3301</li>
 * </ul>
 *
 * @author Carsten Zerbst
 */
public final class GuidHelper {

    /**
     * The first schema version which requires the GUID to be formatted as UUID
     */
    public static final String UUID_REQUIRED_FROM = "3.2.0";

    /**
     * The pattern of the simple type guid from version 3.2.0 on
     */
    public static final Pattern UUID_PATTERN =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private static final int MAX_LENGTH_UNTIL_310 = 40;

    private GuidHelper() {
    }

    /**
     * Check whether the guid has the format required by the schema version.
     *
     * @param version the schema version of the loaded file
     * @param guid    the guid, e.g. the GUIDRef attribute. As GUIDRef is optional, null is accepted.
     * @return a description of the problem, or empty if the guid is valid
     */
    public static Optional<String> validate(OCXSchemaVersion version, String guid) {
        if (guid == null) {
            return Optional.empty();
        }
        if (version.isWithin(UUID_REQUIRED_FROM, null)) {
            if (!UUID_PATTERN.matcher(guid).matches()) {
                return Optional.of(String.format(
                        "The GUID '%s' is invalid: OCX %s requires a UUID formatted as 8-4-4-4-12 hexadecimal digits, e.g. 3f2504e0-4f89-11d3-9a0c-0305e82c3301.",
                        guid, version.getDisplayName()));
            }
            return Optional.empty();
        }
        if (guid.isEmpty() || guid.length() > MAX_LENGTH_UNTIL_310) {
            return Optional.of(String.format(
                    "The GUID '%s' is invalid: OCX %s requires 1 to %d characters, but it has %d.",
                    guid, version.getDisplayName(), MAX_LENGTH_UNTIL_310, guid.length()));
        }
        if (guid.indexOf('\t') >= 0 || guid.indexOf('\r') >= 0 || guid.indexOf('\n') >= 0) {
            return Optional.of(String.format(
                    "The GUID '%s' is invalid: OCX %s does not allow tabs or line breaks.",
                    guid, version.getDisplayName()));
        }
        return Optional.empty();
    }
}
