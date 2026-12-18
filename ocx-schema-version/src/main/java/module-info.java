/*
Copyright 2026 Carsten Zerbst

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
/**
 * The SchemaVersion annotation, used by the JAXB generator (annox) while generating the OCX classes from the merged
 * schema and at runtime by the ocxviewer. It lives in its own package to avoid a split package with the ocxviewer.
 */
module ocxschemaversion {
    exports de.cadoculus.ocxviewer.schemaversion;
}
