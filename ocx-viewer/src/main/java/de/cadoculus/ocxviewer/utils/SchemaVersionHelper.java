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
import de.cadoculus.ocxviewer.schemaversion.SchemaVersion;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;

/**
 * Check whether classes and fields generated from the merged OCX schema are part of a given schema version.
 * The generator transfers the version information of the merged schema into {@link SchemaVersion} annotations
 * on the generated classes and fields. Classes and fields without annotation are part of all versions.
 *
 * @author Carsten Zerbst
 */
public final class SchemaVersionHelper {

    private static final Logger LOG = LogManager.getLogger(SchemaVersionHelper.class);

    private SchemaVersionHelper() {
    }

    /**
     * Check whether the class is part of the given schema version
     *
     * @param version the schema version, e.g. of the loaded file
     * @param clazz   the generated class
     * @return true if the class is part of the version
     */
    public static boolean isInSchema(OCXSchemaVersion version, Class<?> clazz) {
        var annotation = clazz.getAnnotation(SchemaVersion.class);
        return annotation == null || version.isWithin(annotation.from(), annotation.to());
    }

    /**
     * Check whether the field (element or attribute) of the class is part of the given schema version.
     * The field is searched in the class and its super classes. The class itself must be part of the version too.
     *
     * @param version   the schema version, e.g. of the loaded file
     * @param clazz     the generated class
     * @param fieldName the name of the java field, e.g. "flangeRenewalThickness"
     * @return true if the field is part of the version
     */
    public static boolean isInSchema(OCXSchemaVersion version, Class<?> clazz, String fieldName) {
        if (!isInSchema(version, clazz)) {
            return false;
        }
        Field field = findField(clazz, fieldName);
        if (field == null) {
            LOG.warn("no field '{}' found in {} or its super classes", fieldName, clazz.getName());
            return false;
        }
        var annotation = field.getAnnotation(SchemaVersion.class);
        return annotation == null || version.isWithin(annotation.from(), annotation.to());
    }

    private static Field findField(Class<?> clazz, String fieldName) {
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                // try the super class
            }
        }
        return null;
    }
}
