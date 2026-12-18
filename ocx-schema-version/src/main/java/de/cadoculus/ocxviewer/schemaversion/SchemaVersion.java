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
package de.cadoculus.ocxviewer.schemaversion;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * This annotation is used on fields or types to inform about the minimum and maximum version of an element or attribute.
 * For each element which is not part of all schema versions 3.0.0 to 3.3.0, the merged schema
 * (OCX_Schema_merged_33.xsd) contains an annotation element which is then transferred into the generated java class
 * by the jaxb generator. Without an explicit from the element exists since 3.0.0, without an explicit to it is still
 * part of the latest version.
 * Due to the runtime retention policy, the annotation is available at runtime and can be used to check the version of
 * an element or attribute.
 */
@Target({ ElementType.FIELD, ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
public @interface SchemaVersion {
    public String from() default "3.0.0";
    public String to() default "";
}
