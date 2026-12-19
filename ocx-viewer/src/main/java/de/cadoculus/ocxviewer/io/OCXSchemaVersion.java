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
package de.cadoculus.ocxviewer.io;

import de.cadoculus.ocxviewer.schemaversion.SchemaVersion;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The OCX schema versions the application can validate against.
 * Each version points to an XSD bundled under src/main/resources/xsds/vXXX/.
 */
public enum OCXSchemaVersion {

    V300("3.0.0", "/xsds/v300/OCX_Schema.xsd", "V300"),
    V310("3.1.0", "/xsds/v310/OCX_Schema.xsd", "V310"),
    // the released 3.2.0 schema still declares the namespace of its release candidate (V320rc6),
    // so files written against it use that segment; accept the plain V320 as well
    V320("3.2.0", "/xsds/v320/OCX_Schema.xsd", "V320rc6", "V320"),
    // the bundled 3.3.0 schema is release candidate 1 and declares the namespace segment V330rc1
    V330("3.3.0", "/xsds/v330/OCX_Schema.xsd", "V330rc1", "V330");

    /**
     * The version segment inside an OCX target namespace, e.g. {@code V310} in
     * {@code https://3docx.org/fileadmin//ocx_schema//V310//OCX_Schema.xsd}.
     */
    private static final Pattern VERSION_SEGMENT = Pattern.compile("V\\d{3}[A-Za-z0-9]*");

    /**
     * A pre-release version segment, e.g. "V300b4" or "V320rc8"; group 1 is the release segment ("V300", "V320").
     */
    private static final Pattern PRERELEASE_SEGMENT = Pattern.compile("(V\\d{3})(?:b|rc)\\d+");

    private final String displayName;
    private final List<String> namespaceSegments;
    private final String resourcePath;

    OCXSchemaVersion(String displayName, String resourcePath, String... namespaceSegments) {
        this.displayName = displayName;
        this.namespaceSegments = List.of(namespaceSegments);
        this.resourcePath = resourcePath;
    }

    /**
     * Determine the schema version a file declares from its target namespace.
     * Pre-release namespaces (e.g. V300rc7) are mapped to the version they precede.
     *
     * @param namespace the namespace found in the OCX file, may be null
     * @return the matching version (or empty for unknown namespaces)
     */
    public static Optional<OCXSchemaVersion> fromNamespace(String namespace) {
        if (namespace == null) {
            return Optional.empty();
        }
        var matcher = VERSION_SEGMENT.matcher(namespace);
        if (!matcher.find()) {
            return Optional.empty();
        }
        var segment = matcher.group();
        for (var version : values()) {
            if (version.namespaceSegments.contains(segment)) {
                return Optional.of(version);
            }
        }
        // a pre-release namespace (beta or release candidate, e.g. V300b4, V310rc4 or V320rc8) without an explicit
        // alias belongs to the release it precedes; its content is closer to that release than to the latest one
        var prerelease = PRERELEASE_SEGMENT.matcher(segment);
        if (prerelease.matches()) {
            var release = prerelease.group(1);
            for (var version : values()) {
                if (version.namespaceSegments.contains(release)) {
                    return Optional.of(version);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Determine the schema version from its display name, e.g. "3.1.0".
     *
     * @param displayName the version string, e.g. from the schemaVersion attribute of the ocxXML element
     * @return the matching version (or empty for unknown versions)
     */
    public static Optional<OCXSchemaVersion> fromDisplayName(String displayName) {
        if (displayName == null) {
            return Optional.empty();
        }
        for (var version : values()) {
            if (version.displayName.equals(displayName.trim())) {
                return Optional.of(version);
            }
        }
        return Optional.empty();
    }

    /**
     * @return the latest supported schema version
     */
    public static OCXSchemaVersion latest() {
        var all = values();
        return all[all.length - 1];
    }

    /**
     * Compare two version strings like "3.1.0" and "3.2.0" numerically, part by part.
     *
     * @return a negative value, zero or a positive value if v1 is lower, equal or higher than v2
     */
    public static int compare(String v1, String v2) {
        var p1 = v1.trim().split("\\.");
        var p2 = v2.trim().split("\\.");
        for (int i = 0; i < Math.max(p1.length, p2.length); i++) {
            int n1 = i < p1.length ? parsePart(p1[i]) : 0;
            int n2 = i < p2.length ? parsePart(p2[i]) : 0;
            if (n1 != n2) {
                return Integer.compare(n1, n2);
            }
        }
        return 0;
    }

    private static int parsePart(String part) {
        // ignore suffixes like "0rc6"
        var digits = part.replaceAll("\\D.*$", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    /**
     * Check whether this version is within the range given by a {@link SchemaVersion} annotation.
     *
     * @param from the first version containing the element, e.g. "3.2.0"
     * @param to   the last version containing the element, empty if it is still part of the latest version
     * @return true if this version is within the range
     */
    public boolean isWithin(String from, String to) {
        if (from != null && !from.isBlank() && compare(displayName, from) < 0) {
            return false;
        }
        return to == null || to.isBlank() || compare(displayName, to) <= 0;
    }

    /**
     * @return the display name, e.g. "3.1.0"
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return the classpath URL of the bundled XSD, or null if this version is not bundled
     */
    public URL getSchemaResource() {
        return OCXSchemaVersion.class.getResource(resourcePath);
    }

    /**
     * @return true if the XSD for this version is bundled with the application
     */
    public boolean isAvailable() {
        return getSchemaResource() != null;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
