/*
Copyright 2025 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.io;

import org.ocx_schema.v3x.OcxXMLT;

/**
 * Result of reading an OCX file, containing the detected schema version, the original namespace and the parsed
 * OcxXMLT object.
 *
 * @param schemaVersion     the schema version of the file, never null. If the version could not be detected,
 *                          the latest version is assumed, so all available information is shown
 * @param versionDetected   true if the schema version was detected from the namespace or the schemaVersion attribute
 * @param originalNamespace the OCX namespace used in the file
 * @param ocx               the parsed OCX document
 * @param stamp             the state of the file before it was parsed
 * @author Carsten Zerbst
 */
public record OCXReadResult(OCXSchemaVersion schemaVersion, boolean versionDetected, String originalNamespace,
                            OcxXMLT ocx, FileStamp stamp) {
}
